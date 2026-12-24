package com.arogyadesk;

import com.arogyadesk.entity.*;
import com.arogyadesk.entity.enums.AnalysisType;
import com.arogyadesk.entity.enums.ReviewStatus;
import com.arogyadesk.entity.enums.TestResultStatus;
import com.arogyadesk.repository.*;
import com.arogyadesk.service.HealthTrendService;
import com.arogyadesk.service.PdfGenerationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ArogyDeskIntegrationTests {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private PatientRepository patientRepository;
    @Autowired private MedicalReportRepository reportRepository;
    @Autowired private ExtractedReportDataRepository extractedDataRepository;
    @Autowired private AiAnalysisRepository aiAnalysisRepository;
    @Autowired private HealthTrendService healthTrendService;
    @Autowired private PdfGenerationService pdfGenerationService;

    private String loginAndGetToken(String username, String password) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("username", username, "password", password));
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void verifySeededAccountsAndAll30ExcelLogins() throws Exception {
        assertTrue(userRepository.existsByUsername("dr_alisha"));
        assertTrue(userRepository.existsByUsername("receptionist"));
        assertTrue(patientRepository.count() >= 30);

        // Verify staff logins
        loginAndGetToken("dr_alisha", "AlishaDoc@2026!");
        loginAndGetToken("receptionist", "ClinicRec@2026!");

        // Verify generated Excel file and test ALL 30 patient logins from Excel
        Path excelPath = Paths.get("../documents/ArogyDesk_Patient_Login_Credentials.xlsx").toAbsolutePath().normalize();
        if (!Files.exists(excelPath)) {
            excelPath = Paths.get("documents/ArogyDesk_Patient_Login_Credentials.xlsx").toAbsolutePath().normalize();
        }
        assertTrue(Files.exists(excelPath), "Excel credentials file should exist at " + excelPath);

        try (FileInputStream fis = new FileInputStream(excelPath.toFile());
             Workbook wb = new XSSFWorkbook(fis)) {
            Sheet sheet = wb.getSheet("Patient Credentials");
            assertNotNull(sheet);
            assertEquals(30, sheet.getLastRowNum(), "Excel sheet should contain 30 patient rows");

            for (int r = 1; r <= 30; r++) {
                Row row = sheet.getRow(r);
                String username = row.getCell(3).getStringCellValue();
                String password = row.getCell(4).getStringCellValue();
                String role = row.getCell(5).getStringCellValue();
                assertEquals("PATIENT", role);
                loginAndGetToken(username, password);
            }
        }
    }

    @Test
    void verifyRoleRestrictionsAndPatientPrivacy() throws Exception {
        String receptionistToken = loginAndGetToken("receptionist", "ClinicRec@2026!");
        String patient01Token = loginAndGetToken("patient01", "ArogyaP01_Xk9#2");
        String patient02Token = loginAndGetToken("patient02", "ArogyaP02_Lm4@7");

        // Receptionist must NOT access confidential reports, AI analyses, PDFs, or doctor dashboard
        mockMvc.perform(get("/api/reports").header("Authorization", "Bearer " + receptionistToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/reports/analyses").header("Authorization", "Bearer " + receptionistToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/doctor/dashboard").header("Authorization", "Bearer " + receptionistToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/pdfs").header("Authorization", "Bearer " + receptionistToken))
                .andExpect(status().isForbidden());

        // Patient01 must NOT access Patient02 profile
        Patient p2 = patientRepository.findByPatientCode("PAT-1002").orElseThrow();
        mockMvc.perform(get("/api/patients/" + p2.getId()).header("Authorization", "Bearer " + patient01Token))
                .andExpect(status().isForbidden());

        // Patient02 can view own profile
        mockMvc.perform(get("/api/patients/" + p2.getId()).header("Authorization", "Bearer " + patient02Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientCode").value("PAT-1002"));

        // Receptionist can register a patient and search patients
        String newPatPayload = objectMapper.writeValueAsString(Map.of(
                "fullName", "Riya Deshmukh",
                "age", 29,
                "gender", "Female",
                "bloodGroup", "O+",
                "phone", "+91-9876500001"
        ));
        mockMvc.perform(post("/api/patients")
                        .header("Authorization", "Bearer " + receptionistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newPatPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.patientCode").isNotEmpty());

        // Self-registration endpoint works and returns JWT
        String selfRegPayload = objectMapper.writeValueAsString(Map.of(
                "username", "selfreg_test01",
                "password", "TestPass@2026!",
                "fullName", "Kiran Sawant",
                "age", 35,
                "gender", "Male",
                "bloodGroup", "B+"
        ));
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(selfRegPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("PATIENT"))
                .andExpect(jsonPath("$.token").isNotEmpty());

        // Doctor can view dashboard and Swagger OpenAPI spec is accessible
        String doctorToken = loginAndGetToken("dr_alisha", "AlishaDoc@2026!");
        mockMvc.perform(get("/api/doctor/dashboard").header("Authorization", "Bearer " + doctorToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalPatients").value(org.hamcrest.Matchers.greaterThanOrEqualTo(30)));

        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("ArogyDesk AI - Alisha Clinic API"));
    }

    @Test
    void verifyAppointmentBookingAndConflictPrevention() throws Exception {
        String receptionistToken = loginAndGetToken("receptionist", "ClinicRec@2026!");
        Patient p1 = patientRepository.findByPatientCode("PAT-1001").orElseThrow();

        String apptPayload = objectMapper.writeValueAsString(Map.of(
                "patientId", p1.getId(),
                "appointmentDate", "2026-12-15",
                "appointmentTime", "10:00",
                "reason", "CBC Follow-up"
        ));

        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", "Bearer " + receptionistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(apptPayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));

        // Conflicting slot for same doctor/date/time must return 409 Conflict
        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", "Bearer " + receptionistToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(apptPayload))
                .andExpect(status().isConflict());
    }

    @Test
    void verifyPdfBoxTextExtractionAndTesseractOcrAndMissingGeminiConfig() throws Exception {
        String patient01Token = loginAndGetToken("patient01", "ArogyaP01_Xk9#2");

        // 1. Create a real text-based PDF laboratory report in memory
        byte[] pdfBytes;
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document();
            PdfWriter.getInstance(doc, baos);
            doc.open();
            doc.add(new Paragraph("ALISHA DIAGNOSTIC LAB - COMPLETE BLOOD COUNT (CBC)"));
            doc.add(new Paragraph("Hemoglobin: 11.4 g/dL (Reference Range: 12.0 - 15.5 g/dL)"));
            doc.add(new Paragraph("WBC Count: 7200 /cumm (Reference Range: 4000 - 11000 /cumm)"));
            doc.add(new Paragraph("Platelet Count: 245000 /cumm (Reference Range: 150000 - 450000 /cumm)"));
            doc.close();
            pdfBytes = baos.toByteArray();
        }

        MockMultipartFile pdfFile = new MockMultipartFile(
                "files", "cbc_report.pdf", "application/pdf", pdfBytes);

        MvcResult pdfUploadRes = mockMvc.perform(multipart("/api/reports/upload")
                        .file(pdfFile)
                        .param("reportCategory", "CBC / Complete Blood Count")
                        .param("reportDate", "2026-11-10")
                        .header("Authorization", "Bearer " + patient01Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].extractionMethod").value("PDFBOX_TEXT"))
                .andExpect(jsonPath("$[0].analysisStatus").value("EXTRACTED"))
                .andReturn();

        JsonNode uploadedPdfNode = objectMapper.readTree(pdfUploadRes.getResponse().getContentAsString()).get(0);
        long reportId = uploadedPdfNode.get("id").asLong();
        assertTrue(uploadedPdfNode.get("extractedTextPreview").asText().contains("Hemoglobin"));

        // 2. Create a crisp PNG lab report image and test Tesseract OCR
        BufferedImage img = new BufferedImage(900, 260, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 900, 260);
        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.BOLD, 28));
        g.drawString("FASTING BLOOD SUGAR: 132 mg/dL", 40, 80);
        g.drawString("REFERENCE RANGE: 70 - 100 mg/dL", 40, 140);
        g.drawString("HEMOGLOBIN: 12.1 g/dL", 40, 200);
        g.dispose();

        byte[] pngBytes;
        try (ByteArrayOutputStream imgOut = new ByteArrayOutputStream()) {
            ImageIO.write(img, "png", imgOut);
            pngBytes = imgOut.toByteArray();
        }

        MockMultipartFile pngFile = new MockMultipartFile(
                "files", "fbs_scan.png", "image/png", pngBytes);

        MvcResult ocrUploadRes = mockMvc.perform(multipart("/api/reports/upload")
                        .file(pngFile)
                        .param("reportCategory", "Blood Sugar")
                        .param("reportDate", "2026-11-20")
                        .header("Authorization", "Bearer " + patient01Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].extractionMethod").value("TESSERACT_OCR"))
                .andReturn();

        String ocrText = objectMapper.readTree(ocrUploadRes.getResponse().getContentAsString())
                .get(0).get("extractedTextPreview").asText().toUpperCase();
        assertTrue(ocrText.contains("BLOOD") || ocrText.contains("SUGAR") || ocrText.contains("132"),
                "Tesseract OCR should extract readable text from lab image, got: " + ocrText);

        // 2b. Create an image-only (scanned) PDF with no embedded text to verify PDF_OCR fallback
        byte[] scannedPdfBytes;
        try (ByteArrayOutputStream scanPdfOut = new ByteArrayOutputStream()) {
            Document scanDoc = new Document();
            PdfWriter.getInstance(scanDoc, scanPdfOut);
            scanDoc.open();
            com.lowagie.text.Image embeddedImg = com.lowagie.text.Image.getInstance(pngBytes);
            embeddedImg.scaleToFit(500, 220);
            scanDoc.add(embeddedImg);
            scanDoc.close();
            scannedPdfBytes = scanPdfOut.toByteArray();
        }

        MockMultipartFile scannedPdfFile = new MockMultipartFile(
                "files", "scanned_sugar_report.pdf", "application/pdf", scannedPdfBytes);

        MvcResult scannedRes = mockMvc.perform(multipart("/api/reports/upload")
                        .file(scannedPdfFile)
                        .param("reportCategory", "Blood Sugar")
                        .param("reportDate", "2026-11-22")
                        .header("Authorization", "Bearer " + patient01Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].extractionMethod").value("PDF_OCR"))
                .andReturn();

        String scannedOcrText = objectMapper.readTree(scannedRes.getResponse().getContentAsString())
                .get(0).get("extractedTextPreview").asText().toUpperCase();
        assertTrue(scannedOcrText.contains("BLOOD") || scannedOcrText.contains("SUGAR") || scannedOcrText.contains("132"),
                "Scanned PDF OCR fallback should extract text, got: " + scannedOcrText);

        // 3. With missing GEMINI_API_KEY, analysis & chat must return 503 with clear config message (never fake AI!)
        mockMvc.perform(post("/api/reports/" + reportId + "/analyze")
                        .header("Authorization", "Bearer " + patient01Token))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("GEMINI_API_KEY")));

        mockMvc.perform(post("/api/chat")
                        .header("Authorization", "Bearer " + patient01Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("message", "Explain my hemoglobin"))))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("GEMINI_API_KEY")));
    }

    @Test
    void verifyHealthTrendsAndOfficialPdfGeneration() throws Exception {
        Patient p1 = patientRepository.findByPatientCode("PAT-1001").orElseThrow();
        User doc = userRepository.findByUsername("dr_alisha").orElseThrow();

        MedicalReport r1 = new MedicalReport();
        r1.setPatient(p1);
        r1.setUploadedBy(p1.getUser());
        r1.setOriginalFilename("CBC_Oct.pdf");
        r1.setStoredFilename("cbc_oct.pdf");
        r1.setFilePath("target/test-uploads/cbc_oct.pdf");
        r1.setFileType("PDF");
        r1.setFileSize(1200L);
        r1.setReportDate(LocalDate.of(2026, 10, 1));
        r1 = reportRepository.save(r1);

        MedicalReport r2 = new MedicalReport();
        r2.setPatient(p1);
        r2.setUploadedBy(p1.getUser());
        r2.setOriginalFilename("CBC_Nov.pdf");
        r2.setStoredFilename("cbc_nov.pdf");
        r2.setFilePath("target/test-uploads/cbc_nov.pdf");
        r2.setFileType("PDF");
        r2.setFileSize(1250L);
        r2.setReportDate(LocalDate.of(2026, 11, 20));
        r2 = reportRepository.save(r2);

        ExtractedReportData e1 = new ExtractedReportData();
        e1.setReport(r1);
        e1.setPatient(p1);
        e1.setTestName("Hemoglobin");
        e1.setNormalizedTestName("Hemoglobin");
        e1.setMeasuredValue("11.2");
        e1.setNumericValue(11.2);
        e1.setUnit("g/dL");
        e1.setReferenceRange("12.0 - 15.5 g/dL");
        e1.setStatus(TestResultStatus.LOW);
        e1.setTestDate(LocalDate.of(2026, 10, 1));
        extractedDataRepository.save(e1);

        ExtractedReportData e2 = new ExtractedReportData();
        e2.setReport(r2);
        e2.setPatient(p1);
        e2.setTestName("Hemoglobin");
        e2.setNormalizedTestName("Hemoglobin");
        e2.setMeasuredValue("12.1");
        e2.setNumericValue(12.1);
        e2.setUnit("g/dL");
        e2.setReferenceRange("12.0 - 15.5 g/dL");
        e2.setStatus(TestResultStatus.NORMAL);
        e2.setTestDate(LocalDate.of(2026, 11, 20));
        extractedDataRepository.save(e2);

        healthTrendService.recomputeTrendsForPatient(p1.getId());

        AiAnalysis analysis = new AiAnalysis();
        analysis.setPatient(p1);
        analysis.setAnalysisCode("ANA-TEST01");
        analysis.setAnalysisType(AnalysisType.CONSOLIDATED);
        analysis.setReportIdsCsv(r1.getId() + "," + r2.getId());
        analysis.setReportNamesSummary("CBC_Oct.pdf, CBC_Nov.pdf");
        analysis.setReportsAnalyzedSection("Analyzed October and November CBC reports.");
        analysis.setNormalFindingsSection("Hemoglobin in latest report (12.1 g/dL) is within the printed reference range.");
        analysis.setAbnormalFindingsSection("Earlier October Hemoglobin (11.2 g/dL) was below the reference range.");
        analysis.setSimpleExplanationSection("Hemoglobin carries oxygen in red blood cells.");
        analysis.setHealthSuggestionsSection("Maintain balanced nutrition and share both reports with Dr. Alisha.");
        analysis.setDoctorQuestionsSection("1. Should I repeat CBC in 3 months?");
        analysis.setAttentionLevel("ROUTINE");
        analysis.setDisclaimerText("AI-generated preliminary medical information for educational purposes only.");
        analysis.setReviewStatus(ReviewStatus.REVIEWED);
        analysis = aiAnalysisRepository.save(analysis);

        DoctorReview review = new DoctorReview();
        review.setAnalysis(analysis);
        review.setDoctor(doc);
        review.setReviewStatus(ReviewStatus.REVIEWED);
        review.setDoctorRemarks("Reviewed in test verification.");

        byte[] pdfBytes = pdfGenerationService.buildPdfBytes(analysis, p1, review, "ALC-PDF-TEST01");
        assertNotNull(pdfBytes);
        assertTrue(pdfBytes.length > 1000);
        String header = new String(pdfBytes, 0, 5);
        assertEquals("%PDF-", header);

        // Save a clearly marked fictional demo PDF sample in documents/
        Path docsDir = Paths.get("../documents").toAbsolutePath().normalize();
        if (!Files.isDirectory(docsDir)) {
            docsDir = Paths.get("documents").toAbsolutePath().normalize();
        }
        Files.createDirectories(docsDir);
        Files.write(docsDir.resolve("DEMO_Sample_Medical_Summary.pdf"), pdfBytes);
        assertTrue(Files.exists(docsDir.resolve("DEMO_Sample_Medical_Summary.pdf")));
    }
}
