package com.arogyadesk.service;

import com.arogyadesk.dto.ReportDtos;
import com.arogyadesk.dto.TrendDtos;
import com.arogyadesk.entity.*;
import com.arogyadesk.exception.ApiException;
import com.arogyadesk.exception.ResourceNotFoundException;
import com.arogyadesk.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowagie.text.*;
import com.lowagie.text.Font;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

@Service
public class PdfGenerationService {

    // Exact ArogyDesk AI Color Palette
    private static final Color PRIMARY_PURPLE = new Color(0x77, 0x4D, 0x78);
    private static final Color SECONDARY_PURPLE = new Color(0xAF, 0x8E, 0xB1);
    private static final Color SOFT_GREEN = new Color(0xB7, 0xD0, 0xCC);
    private static final Color CREAM = new Color(0xF1, 0xE3, 0xC4);
    private static final Color DARK_TEXT = new Color(0x2B, 0x22, 0x2D);
    private static final Color MUTED_TEXT = new Color(0x5E, 0x54, 0x62);
    private static final Color LIGHT_BG = new Color(0xFA, 0xF7, 0xFA);

    private final AiAnalysisRepository aiAnalysisRepository;
    private final DoctorReviewRepository doctorReviewRepository;
    private final GeneratedMedicalPdfRepository pdfRepository;
    private final FileStorageService fileStorageService;
    private final AuthService authService;
    private final ObjectMapper objectMapper;

    public PdfGenerationService(
            AiAnalysisRepository aiAnalysisRepository,
            DoctorReviewRepository doctorReviewRepository,
            GeneratedMedicalPdfRepository pdfRepository,
            FileStorageService fileStorageService,
            AuthService authService,
            ObjectMapper objectMapper) {
        this.aiAnalysisRepository = aiAnalysisRepository;
        this.doctorReviewRepository = doctorReviewRepository;
        this.pdfRepository = pdfRepository;
        this.fileStorageService = fileStorageService;
        this.authService = authService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public TrendDtos.GeneratedPdfResponse generateMedicalSummaryPdf(Long analysisId) {
        AiAnalysis analysis = aiAnalysisRepository.findById(analysisId)
                .orElseThrow(() -> new ResourceNotFoundException("AI analysis not found."));
        Patient patient = analysis.getPatient();
        authService.verifyPatientMedicalAccess(patient.getId());

        User current = authService.getCurrentUser();
        DoctorReview latestReview = doctorReviewRepository
                .findTopByAnalysisIdOrderByReviewedAtDesc(analysis.getId())
                .orElse(null);

        String pdfReportId = "ALC-PDF-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        String fileName = "AlishaClinic_Summary_" + patient.getPatientCode() + "_" + pdfReportId + ".pdf";
        Path targetPath = fileStorageService.getPdfStorageDirectory().resolve(fileName).normalize();

        byte[] pdfBytes = buildPdfBytes(analysis, patient, latestReview, pdfReportId);
        try {
            Files.createDirectories(targetPath.getParent());
            Files.write(targetPath, pdfBytes);
        } catch (IOException e) {
            throw new ApiException("Could not save generated medical PDF.", HttpStatus.INTERNAL_SERVER_ERROR);
        }

        GeneratedMedicalPdf record = pdfRepository.findByAnalysisId(analysis.getId()).orElse(new GeneratedMedicalPdf());
        record.setPatient(patient);
        record.setAnalysis(analysis);
        record.setPdfReportId(pdfReportId);
        record.setFileName(fileName);
        record.setFilePath(targetPath.toString());
        record.setGeneratedBy(current);
        record = pdfRepository.save(record);

        return toResponse(record);
    }

    @Transactional(readOnly = true)
    public List<TrendDtos.GeneratedPdfResponse> getPdfsForPatient(Long patientId) {
        authService.verifyPatientMedicalAccess(patientId);
        return pdfRepository.findByPatientIdOrderByGeneratedAtDesc(patientId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<TrendDtos.GeneratedPdfResponse> getMyOrAllPdfs() {
        User current = authService.getCurrentUser();
        if (current.getRole().name().equals("PATIENT")) {
            Patient own = authService.getCurrentPatient();
            return getPdfsForPatient(own.getId());
        }
        if (current.getRole().name().equals("DOCTOR")) {
            return pdfRepository.findAllByOrderByGeneratedAtDesc()
                    .stream().map(this::toResponse).toList();
        }
        throw new com.arogyadesk.exception.ForbiddenException("Receptionists cannot access confidential medical PDFs.");
    }

    public GeneratedMedicalPdf getPdfEntityAuthorized(Long pdfId) {
        GeneratedMedicalPdf pdf = pdfRepository.findById(pdfId)
                .orElseThrow(() -> new ResourceNotFoundException("Generated PDF not found."));
        authService.verifyPatientMedicalAccess(pdf.getPatient().getId());
        return pdf;
    }

    public byte[] downloadPdfBytes(Long pdfId) {
        GeneratedMedicalPdf pdf = getPdfEntityAuthorized(pdfId);
        return fileStorageService.readPrivateFileBytes(pdf.getFilePath());
    }

    public byte[] buildPdfBytes(AiAnalysis analysis, Patient patient, DoctorReview review, String pdfReportId) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A4, 36, 36, 36, 44);
            PdfWriter writer = PdfWriter.getInstance(doc, out);
            writer.setPageEvent(new ClinicFooterEvent(pdfReportId));
            doc.open();

            Font titleFont = new Font(Font.HELVETICA, 18, Font.BOLD, Color.WHITE);
            Font subtitleFont = new Font(Font.HELVETICA, 9.5f, Font.NORMAL, CREAM);
            Font logoFont = new Font(Font.HELVETICA, 16, Font.BOLD, PRIMARY_PURPLE);
            Font sectionFont = new Font(Font.HELVETICA, 11.5f, Font.BOLD, PRIMARY_PURPLE);
            Font labelFont = new Font(Font.HELVETICA, 9.5f, Font.BOLD, DARK_TEXT);
            Font bodyFont = new Font(Font.HELVETICA, 9.5f, Font.NORMAL, DARK_TEXT);
            Font smallMuted = new Font(Font.HELVETICA, 8.5f, Font.NORMAL, MUTED_TEXT);
            Font tableHeaderFont = new Font(Font.HELVETICA, 9, Font.BOLD, Color.WHITE);

            // Header Banner with Logo Placeholder
            PdfPTable headerTable = new PdfPTable(new float[]{1.2f, 4.8f, 2.5f});
            headerTable.setWidthPercentage(100);

            PdfPCell logoCell = new PdfPCell();
            logoCell.setBackgroundColor(CREAM);
            logoCell.setBorderColor(PRIMARY_PURPLE);
            logoCell.setBorderWidth(1.5f);
            logoCell.setHorizontalAlignment(Element.ALIGN_CENTER);
            logoCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
            logoCell.setPadding(10);
            Paragraph logoPara = new Paragraph("AC+", logoFont);
            logoPara.setAlignment(Element.ALIGN_CENTER);
            Paragraph logoSub = new Paragraph("CLINIC", new Font(Font.HELVETICA, 7, Font.BOLD, PRIMARY_PURPLE));
            logoSub.setAlignment(Element.ALIGN_CENTER);
            logoCell.addElement(logoPara);
            logoCell.addElement(logoSub);
            headerTable.addCell(logoCell);

            PdfPCell clinicCell = new PdfPCell();
            clinicCell.setBackgroundColor(PRIMARY_PURPLE);
            clinicCell.setBorder(Rectangle.NO_BORDER);
            clinicCell.setPadding(12);
            clinicCell.addElement(new Paragraph("ALISHA CLINIC", titleFont));
            clinicCell.addElement(new Paragraph("ArogyDesk AI – Preliminary Medical Report Summary", subtitleFont));
            clinicCell.addElement(new Paragraph("Consulting Physician: Dr. Alisha", subtitleFont));
            headerTable.addCell(clinicCell);

            PdfPCell metaCell = new PdfPCell();
            metaCell.setBackgroundColor(PRIMARY_PURPLE);
            metaCell.setBorder(Rectangle.NO_BORDER);
            metaCell.setPadding(12);
            metaCell.setHorizontalAlignment(Element.ALIGN_RIGHT);
            Paragraph idP = new Paragraph("Report ID:\n" + pdfReportId, new Font(Font.HELVETICA, 8.5f, Font.BOLD, CREAM));
            idP.setAlignment(Element.ALIGN_RIGHT);
            Paragraph dateP = new Paragraph("\nGenerated:\n" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a")),
                    new Font(Font.HELVETICA, 8, Font.NORMAL, Color.WHITE));
            dateP.setAlignment(Element.ALIGN_RIGHT);
            metaCell.addElement(idP);
            metaCell.addElement(dateP);
            headerTable.addCell(metaCell);

            doc.add(headerTable);
            doc.add(Chunk.NEWLINE);

            // Patient Information & Status Card
            PdfPTable infoTable = new PdfPTable(new float[]{1f, 1f});
            infoTable.setWidthPercentage(100);
            addInfoRow(infoTable, "Patient Name", patient.getFullName(), "Patient ID", patient.getPatientCode(), labelFont, bodyFont);
            addInfoRow(infoTable, "Age / Gender",
                    (patient.getAge() != null ? patient.getAge() + " yrs" : "N/A") + " / " + (patient.getGender() != null ? patient.getGender() : "N/A"),
                    "Blood Group", patient.getBloodGroup() != null ? patient.getBloodGroup() : "N/A", labelFont, bodyFont);
            addInfoRow(infoTable, "Analysis Type", analysis.getAnalysisType().name() + " (" + analysis.getAnalysisCode() + ")",
                    "Doctor Review Status", formatReviewStatus(analysis.getReviewStatus().name()), labelFont, bodyFont);
            addInfoRow(infoTable, "Attention Level", safe(analysis.getAttentionLevel()),
                    "Uploaded Reports", safe(analysis.getReportNamesSummary()), labelFont, bodyFont);
            doc.add(infoTable);
            doc.add(Chunk.NEWLINE);

            // Test Results Table
            addSectionHeading(doc, "Laboratory Test Results", sectionFont);
            List<ReportDtos.ExtractedTestItemDto> tests = parseImportantResults(analysis.getImportantResultsJson());
            if (tests.isEmpty()) {
                Paragraph emptyP = new Paragraph("No structured numeric test parameters were extracted from the uploaded document(s). Manual verification recommended.", bodyFont);
                emptyP.setSpacingAfter(8);
                doc.add(emptyP);
            } else {
                PdfPTable testTable = new PdfPTable(new float[]{2.4f, 1.3f, 1.0f, 1.8f, 1.4f});
                testTable.setWidthPercentage(100);
                testTable.setHeaderRows(1);
                String[] headers = {"Test Name", "Measured Value", "Unit", "Reference Range", "Status"};
                for (String h : headers) {
                    PdfPCell c = new PdfPCell(new Phrase(h, tableHeaderFont));
                    c.setBackgroundColor(PRIMARY_PURPLE);
                    c.setPadding(6);
                    c.setBorderColor(SECONDARY_PURPLE);
                    testTable.addCell(c);
                }
                boolean alt = false;
                for (ReportDtos.ExtractedTestItemDto t : tests) {
                    Color rowBg = alt ? LIGHT_BG : Color.WHITE;
                    alt = !alt;
                    addTableCell(testTable, safe(t.getTestName()), bodyFont, rowBg);
                    addTableCell(testTable, safe(t.getMeasuredValue()), labelFont, rowBg);
                    addTableCell(testTable, safe(t.getUnit()), bodyFont, rowBg);
                    addTableCell(testTable, safe(t.getReferenceRange()), bodyFont, rowBg);
                    Color statusBg = "NORMAL".equals(String.valueOf(t.getStatus())) ? SOFT_GREEN : CREAM;
                    addTableCell(testTable, t.getStatus() != null ? t.getStatus().name() : "N/A", labelFont, statusBg);
                }
                doc.add(testTable);
            }
            doc.add(Chunk.NEWLINE);

            // Structured Summary Sections
            addSectionBlock(doc, "Reports Analyzed", safe(analysis.getReportsAnalyzedSection()), sectionFont, bodyFont);
            addSectionBlock(doc, "Normal Findings", safe(analysis.getNormalFindingsSection()), sectionFont, bodyFont);
            addSectionBlock(doc, "Abnormal / Attention Findings", safe(analysis.getAbnormalFindingsSection()), sectionFont, bodyFont);
            addSectionBlock(doc, "Explanation in Simple Language", safe(analysis.getSimpleExplanationSection()), sectionFont, bodyFont);
            addSectionBlock(doc, "General Health Suggestions", safe(analysis.getHealthSuggestionsSection()), sectionFont, bodyFont);
            addSectionBlock(doc, "Questions to Discuss with Dr. Alisha", safe(analysis.getDoctorQuestionsSection()), sectionFont, bodyFont);

            // Doctor Review Box
            PdfPTable reviewBox = new PdfPTable(1);
            reviewBox.setWidthPercentage(100);
            PdfPCell rc = new PdfPCell();
            rc.setBackgroundColor(SOFT_GREEN);
            rc.setBorderColor(PRIMARY_PURPLE);
            rc.setBorderWidth(1f);
            rc.setPadding(8);
            rc.addElement(new Paragraph("Doctor Review & Remarks", sectionFont));
            String reviewText = "Status: " + formatReviewStatus(analysis.getReviewStatus().name());
            if (review != null && review.getDoctorRemarks() != null && !review.getDoctorRemarks().isBlank()) {
                reviewText += "\nDoctor Remarks (" + review.getDoctor().getFullName() + "): " + review.getDoctorRemarks();
            } else {
                reviewText += "\nRemarks: Awaiting Dr. Alisha's clinical remarks.";
            }
            rc.addElement(new Paragraph(reviewText, bodyFont));
            reviewBox.addCell(rc);
            doc.add(reviewBox);
            doc.add(Chunk.NEWLINE);

            // Mandatory Medical Disclaimer Box
            PdfPTable discBox = new PdfPTable(1);
            discBox.setWidthPercentage(100);
            PdfPCell dc = new PdfPCell();
            dc.setBackgroundColor(CREAM);
            dc.setBorderColor(PRIMARY_PURPLE);
            dc.setBorderWidth(1f);
            dc.setPadding(8);
            dc.addElement(new Paragraph("Medical Disclaimer", labelFont));
            dc.addElement(new Paragraph(safe(analysis.getDisclaimerText()), smallMuted));
            discBox.addCell(dc);
            doc.add(discBox);

            doc.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new ApiException("Failed to generate medical summary PDF: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    private void addInfoRow(PdfPTable table, String l1, String v1, String l2, String v2, Font lf, Font bf) {
        PdfPCell c1 = new PdfPCell();
        c1.setBackgroundColor(LIGHT_BG);
        c1.setBorderColor(SECONDARY_PURPLE);
        c1.setPadding(6);
        Phrase p1 = new Phrase();
        p1.add(new Chunk(l1 + ": ", lf));
        p1.add(new Chunk(v1, bf));
        c1.addElement(p1);

        PdfPCell c2 = new PdfPCell();
        c2.setBackgroundColor(LIGHT_BG);
        c2.setBorderColor(SECONDARY_PURPLE);
        c2.setPadding(6);
        Phrase p2 = new Phrase();
        p2.add(new Chunk(l2 + ": ", lf));
        p2.add(new Chunk(v2, bf));
        c2.addElement(p2);

        table.addCell(c1);
        table.addCell(c2);
    }

    private void addSectionHeading(Document doc, String title, Font sectionFont) throws DocumentException {
        Paragraph p = new Paragraph(title, sectionFont);
        p.setSpacingBefore(4);
        p.setSpacingAfter(4);
        doc.add(p);
    }

    private void addSectionBlock(Document doc, String title, String content, Font sectionFont, Font bodyFont) throws DocumentException {
        if (content.isBlank()) {
            return;
        }
        addSectionHeading(doc, title, sectionFont);
        Paragraph p = new Paragraph(content, bodyFont);
        p.setSpacingAfter(8);
        doc.add(p);
    }

    private void addTableCell(PdfPTable table, String text, Font font, Color bg) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setBackgroundColor(bg);
        cell.setBorderColor(SECONDARY_PURPLE);
        cell.setPadding(5);
        table.addCell(cell);
    }

    private List<ReportDtos.ExtractedTestItemDto> parseImportantResults(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    private String formatReviewStatus(String raw) {
        return raw.replace('_', ' ');
    }

    private String safe(String val) {
        return val != null ? val : "";
    }

    public TrendDtos.GeneratedPdfResponse toResponse(GeneratedMedicalPdf pdf) {
        TrendDtos.GeneratedPdfResponse dto = new TrendDtos.GeneratedPdfResponse();
        dto.setId(pdf.getId());
        dto.setPatientId(pdf.getPatient().getId());
        dto.setPatientName(pdf.getPatient().getFullName());
        dto.setPatientCode(pdf.getPatient().getPatientCode());
        dto.setAnalysisId(pdf.getAnalysis().getId());
        dto.setAnalysisCode(pdf.getAnalysis().getAnalysisCode());
        dto.setPdfReportId(pdf.getPdfReportId());
        dto.setFileName(pdf.getFileName());
        dto.setGeneratedAt(pdf.getGeneratedAt());
        return dto;
    }

    private static class ClinicFooterEvent extends PdfPageEventHelper {
        private final String pdfReportId;
        private final Font footerFont = new Font(Font.HELVETICA, 8, Font.ITALIC, MUTED_TEXT);

        ClinicFooterEvent(String pdfReportId) {
            this.pdfReportId = pdfReportId;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document) {
            ColumnText.showTextAligned(
                    writer.getDirectContent(),
                    Element.ALIGN_CENTER,
                    new Phrase("Alisha Clinic • ArogyDesk AI Preliminary Summary • " + pdfReportId + " • Page " + writer.getPageNumber(), footerFont),
                    (document.left() + document.right()) / 2,
                    document.bottom() - 18,
                    0
            );
        }
    }
}
