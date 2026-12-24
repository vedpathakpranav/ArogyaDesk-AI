package com.arogyadesk.service;

import com.arogyadesk.dto.ReportDtos;
import com.arogyadesk.entity.*;
import com.arogyadesk.entity.enums.*;
import com.arogyadesk.exception.ApiException;
import com.arogyadesk.exception.ForbiddenException;
import com.arogyadesk.exception.ResourceNotFoundException;
import com.arogyadesk.repository.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.*;

@Service
public class MedicalReportService {

    private final MedicalReportRepository reportRepository;
    private final ExtractedReportDataRepository extractedDataRepository;
    private final AiAnalysisRepository aiAnalysisRepository;
    private final DoctorReviewRepository doctorReviewRepository;
    private final GeneratedMedicalPdfRepository pdfRepository;
    private final PatientRepository patientRepository;
    private final FileStorageService fileStorageService;
    private final OcrAndPdfExtractionService extractionService;
    private final GeminiService geminiService;
    private final HealthTrendService healthTrendService;
    private final PdfGenerationService pdfGenerationService;
    private final AuthService authService;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate requiresNewTxTemplate;

    public MedicalReportService(
            MedicalReportRepository reportRepository,
            ExtractedReportDataRepository extractedDataRepository,
            AiAnalysisRepository aiAnalysisRepository,
            DoctorReviewRepository doctorReviewRepository,
            GeneratedMedicalPdfRepository pdfRepository,
            PatientRepository patientRepository,
            FileStorageService fileStorageService,
            OcrAndPdfExtractionService extractionService,
            GeminiService geminiService,
            HealthTrendService healthTrendService,
            PdfGenerationService pdfGenerationService,
            AuthService authService,
            ObjectMapper objectMapper,
            PlatformTransactionManager transactionManager) {
        this.reportRepository = reportRepository;
        this.extractedDataRepository = extractedDataRepository;
        this.aiAnalysisRepository = aiAnalysisRepository;
        this.doctorReviewRepository = doctorReviewRepository;
        this.pdfRepository = pdfRepository;
        this.patientRepository = patientRepository;
        this.fileStorageService = fileStorageService;
        this.extractionService = extractionService;
        this.geminiService = geminiService;
        this.healthTrendService = healthTrendService;
        this.pdfGenerationService = pdfGenerationService;
        this.authService = authService;
        this.objectMapper = objectMapper;
        this.requiresNewTxTemplate = new TransactionTemplate(transactionManager);
        this.requiresNewTxTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @Transactional
    public List<ReportDtos.MedicalReportResponse> uploadReports(
            List<MultipartFile> files,
            Long patientIdParam,
            String reportCategory,
            LocalDate reportDate) {

        if (files == null || files.isEmpty()) {
            throw new ApiException("Please select at least one report file to upload.", HttpStatus.BAD_REQUEST);
        }

        User current = authService.getCurrentUser();
        Patient patient;
        if (current.getRole() == Role.PATIENT) {
            patient = authService.getCurrentPatient();
        } else if (current.getRole() == Role.DOCTOR) {
            if (patientIdParam == null) {
                throw new ApiException("Patient ID is required when Doctor uploads a report.", HttpStatus.BAD_REQUEST);
            }
            patient = patientRepository.findById(patientIdParam)
                    .orElseThrow(() -> new ResourceNotFoundException("Patient not found."));
        } else {
            throw new ForbiddenException("Receptionists cannot upload or view confidential medical reports.");
        }

        String batchId = "BATCH-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        List<ReportDtos.MedicalReportResponse> responses = new ArrayList<>();

        for (MultipartFile file : files) {
            FileStorageService.StoredFileResult stored = fileStorageService.storeReportFile(file, patient.getPatientCode());

            MedicalReport report = new MedicalReport();
            report.setPatient(patient);
            report.setUploadedBy(current);
            report.setOriginalFilename(stored.originalFilename);
            report.setStoredFilename(stored.storedFilename);
            report.setFilePath(stored.filePath);
            report.setFileType(stored.fileType);
            report.setFileSize(stored.fileSize);
            report.setReportCategory(reportCategory != null && !reportCategory.isBlank() ? reportCategory.trim() : "Laboratory Report");
            report.setReportDate(reportDate != null ? reportDate : LocalDate.now());
            report.setBatchId(batchId);

            try {
                OcrAndPdfExtractionService.ExtractionResult ext = extractionService.extractText(stored.filePath, stored.fileType);
                report.setExtractionMethod(ext.extractionMethod);
                report.setExtractedText(ext.extractedText);
                report.setOcrConfidenceNote(ext.confidenceNote);
                if (ext.extractedText == null || ext.extractedText.replaceAll("\\s+", "").length() < 20) {
                    report.setAnalysisStatus(ReportAnalysisStatus.MANUAL_VERIFICATION_NEEDED);
                } else {
                    report.setAnalysisStatus(ReportAnalysisStatus.EXTRACTED);
                }
            } catch (Exception ex) {
                report.setExtractionMethod("FAILED");
                report.setOcrConfidenceNote("Extraction failed: " + ex.getMessage());
                report.setAnalysisStatus(ReportAnalysisStatus.FAILED);
            }

            report = reportRepository.save(report);
            responses.add(toReportResponse(report));
        }

        return responses;
    }

    @Transactional
    public ReportDtos.MedicalReportResponse extractTextForReport(Long reportId) {
        MedicalReport report = getAuthorizedReportEntity(reportId);
        OcrAndPdfExtractionService.ExtractionResult ext = extractionService.extractText(report.getFilePath(), report.getFileType());
        report.setExtractionMethod(ext.extractionMethod);
        report.setExtractedText(ext.extractedText);
        report.setOcrConfidenceNote(ext.confidenceNote);
        report.setAnalysisStatus(
                (ext.extractedText == null || ext.extractedText.replaceAll("\\s+", "").length() < 20)
                        ? ReportAnalysisStatus.MANUAL_VERIFICATION_NEEDED
                        : ReportAnalysisStatus.EXTRACTED
        );
        report = reportRepository.save(report);
        return toReportResponse(report);
    }

    @Transactional
    public ReportDtos.AiAnalysisResponse analyzeReports(List<Long> reportIds) {
        if (reportIds == null || reportIds.isEmpty()) {
            throw new ApiException("Please select at least one report to analyze.", HttpStatus.BAD_REQUEST);
        }

        List<MedicalReport> reports = new ArrayList<>();
        Long patientId = null;
        for (Long id : reportIds) {
            MedicalReport r = getAuthorizedReportEntity(id);
            if (patientId == null) {
                patientId = r.getPatient().getId();
            } else if (!patientId.equals(r.getPatient().getId())) {
                throw new ApiException("All reports in one analysis must belong to the same patient.", HttpStatus.BAD_REQUEST);
            }
            if (r.getExtractedText() == null || r.getExtractedText().isBlank()) {
                OcrAndPdfExtractionService.ExtractionResult ext = extractionService.extractText(r.getFilePath(), r.getFileType());
                r.setExtractionMethod(ext.extractionMethod);
                r.setExtractedText(ext.extractedText);
                r.setOcrConfidenceNote(ext.confidenceNote);
                r = reportRepository.save(r);
            }
            reports.add(r);
        }

        Patient patient = reports.get(0).getPatient();
        boolean consolidated = reports.size() > 1;
        JsonNode aiJson;
        try {
            aiJson = geminiService.analyzeMedicalReports(patient, reports, consolidated);
        } catch (RuntimeException ex) {
            markReportsPendingAiReview(reports);
            throw ex;
        }

        // Save structured test items extracted by Gemini
        List<ReportDtos.ExtractedTestItemDto> extractedItems = new ArrayList<>();
        JsonNode testsNode = aiJson.path("extractedTests");
        Set<Long> clearedReportIds = new HashSet<>();

        if (testsNode.isArray()) {
            for (JsonNode itemNode : testsNode) {
                Long targetReportId = itemNode.path("reportId").asLong(reports.get(0).getId());
                MedicalReport targetReport = reports.stream()
                        .filter(r -> r.getId().equals(targetReportId))
                        .findFirst()
                        .orElse(reports.get(0));

                if (!clearedReportIds.contains(targetReport.getId())) {
                    extractedDataRepository.deleteByReportId(targetReport.getId());
                    extractedDataRepository.flush();
                    clearedReportIds.add(targetReport.getId());
                }

                ExtractedReportData data = new ExtractedReportData();
                data.setReport(targetReport);
                data.setPatient(patient);
                data.setTestName(itemNode.path("testName").asText("Unnamed Test"));
                data.setNormalizedTestName(itemNode.path("normalizedTestName").asText(data.getTestName()));
                data.setMeasuredValue(itemNode.path("measuredValue").asText(""));
                if (!itemNode.path("numericValue").isNull() && itemNode.path("numericValue").isNumber()) {
                    data.setNumericValue(itemNode.path("numericValue").asDouble());
                }
                data.setUnit(itemNode.path("unit").asText(""));
                data.setReferenceRange(itemNode.path("referenceRange").asText("Not provided on report"));
                if (!itemNode.path("refLow").isNull() && itemNode.path("refLow").isNumber()) {
                    data.setRefLow(itemNode.path("refLow").asDouble());
                }
                if (!itemNode.path("refHigh").isNull() && itemNode.path("refHigh").isNumber()) {
                    data.setRefHigh(itemNode.path("refHigh").asDouble());
                }
                data.setStatus(parseTestStatus(itemNode.path("status").asText("NORMAL")));
                data.setTestDate(parseLocalDateOrFallback(itemNode.path("testDate").asText(null), targetReport.getReportDate()));
                data.setNotes(itemNode.path("notes").asText(""));

                data = extractedDataRepository.save(data);
                extractedItems.add(toExtractedDto(data));
            }
        }

        for (MedicalReport r : reports) {
            boolean hasManualFlag = extractedItems.stream()
                    .anyMatch(t -> t.getReportId().equals(r.getId()) && t.getStatus() == TestResultStatus.MANUAL_VERIFICATION);
            r.setAnalysisStatus(hasManualFlag ? ReportAnalysisStatus.MANUAL_VERIFICATION_NEEDED : ReportAnalysisStatus.ANALYZED);
            reportRepository.save(r);
        }

        // Recompute health trends when new results arrive
        healthTrendService.recomputeTrendsForPatient(patient.getId());

        AiAnalysis analysis = new AiAnalysis();
        analysis.setPatient(patient);
        analysis.setAnalysisCode("ANA-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        analysis.setAnalysisType(consolidated ? AnalysisType.CONSOLIDATED : AnalysisType.SINGLE);
        analysis.setReportIdsCsv(String.join(",", reports.stream().map(r -> String.valueOf(r.getId())).toList()));
        analysis.setReportNamesSummary(String.join(", ", reports.stream().map(MedicalReport::getOriginalFilename).toList()));
        analysis.setPatientInfoSection(aiJson.path("patientInfoSection").asText(""));
        analysis.setReportsAnalyzedSection(aiJson.path("reportsAnalyzedSection").asText(""));
        analysis.setNormalFindingsSection(aiJson.path("normalFindingsSection").asText(""));
        analysis.setAbnormalFindingsSection(aiJson.path("abnormalFindingsSection").asText(""));
        analysis.setSimpleExplanationSection(aiJson.path("simpleExplanationSection").asText(""));
        analysis.setHealthSuggestionsSection(aiJson.path("healthSuggestionsSection").asText(""));
        analysis.setDoctorQuestionsSection(aiJson.path("doctorQuestionsSection").asText(""));
        analysis.setAttentionLevel(aiJson.path("attentionLevel").asText("MODERATE - SCHEDULE DOCTOR REVIEW"));
        analysis.setDisclaimerText(GeminiService.MANDATORY_DISCLAIMER);
        try {
            analysis.setImportantResultsJson(objectMapper.writeValueAsString(extractedItems));
            analysis.setFullStructuredJson(objectMapper.writeValueAsString(aiJson));
        } catch (Exception ignored) {
        }
        analysis.setReviewStatus(ReviewStatus.PENDING_REVIEW);

        analysis = aiAnalysisRepository.save(analysis);

        // Automatically generate preliminary clinic PDF from saved analysis data
        pdfGenerationService.generateMedicalSummaryPdf(analysis.getId());

        return toAnalysisResponse(analysis);
    }

    private void markReportsPendingAiReview(List<MedicalReport> reports) {
        List<Long> ids = reports.stream().map(MedicalReport::getId).toList();
        requiresNewTxTemplate.executeWithoutResult(status -> {
            List<MedicalReport> freshReports = reportRepository.findAllById(ids);
            for (MedicalReport r : freshReports) {
                r.setAnalysisStatus(ReportAnalysisStatus.PENDING_AI_REVIEW);
                r.setOcrConfidenceNote("Pending AI review: AI analysis was temporarily unavailable. Your extracted report is saved safely.");
                reportRepository.save(r);
            }
        });
    }

    @Transactional(readOnly = true)
    public List<ReportDtos.MedicalReportResponse> getReports(Long patientIdParam) {
        User current = authService.getCurrentUser();
        if (current.getRole() == Role.RECEPTIONIST) {
            throw new ForbiddenException("Receptionists cannot access confidential medical reports.");
        }
        if (current.getRole() == Role.PATIENT) {
            Patient own = authService.getCurrentPatient();
            return reportRepository.findByPatientIdOrderByUploadedAtDesc(own.getId())
                    .stream().map(this::toReportResponse).toList();
        }
        if (patientIdParam != null) {
            return reportRepository.findByPatientIdOrderByUploadedAtDesc(patientIdParam)
                    .stream().map(this::toReportResponse).toList();
        }
        return reportRepository.findAll().stream()
                .sorted(Comparator.comparing(MedicalReport::getUploadedAt).reversed())
                .map(this::toReportResponse).toList();
    }

    @Transactional(readOnly = true)
    public ReportDtos.MedicalReportResponse getReportDetails(Long reportId) {
        MedicalReport report = getAuthorizedReportEntity(reportId);
        return toReportResponse(report);
    }

    public byte[] downloadOriginalReport(Long reportId) {
        MedicalReport report = getAuthorizedReportEntity(reportId);
        return fileStorageService.readPrivateFileBytes(report.getFilePath());
    }

    public MedicalReport getAuthorizedReportEntity(Long reportId) {
        MedicalReport report = reportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Medical report not found."));
        authService.verifyPatientMedicalAccess(report.getPatient().getId());
        return report;
    }

    @Transactional(readOnly = true)
    public List<ReportDtos.AiAnalysisResponse> getAnalyses(Long patientIdParam) {
        User current = authService.getCurrentUser();
        if (current.getRole() == Role.RECEPTIONIST) {
            throw new ForbiddenException("Receptionists cannot access confidential AI medical analyses.");
        }
        if (current.getRole() == Role.PATIENT) {
            Patient own = authService.getCurrentPatient();
            return aiAnalysisRepository.findByPatientIdOrderByCreatedAtDesc(own.getId())
                    .stream().map(this::toAnalysisResponse).toList();
        }
        if (patientIdParam != null) {
            return aiAnalysisRepository.findByPatientIdOrderByCreatedAtDesc(patientIdParam)
                    .stream().map(this::toAnalysisResponse).toList();
        }
        return aiAnalysisRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(this::toAnalysisResponse).toList();
    }

    @Transactional(readOnly = true)
    public ReportDtos.AiAnalysisResponse getAnalysisById(Long analysisId) {
        AiAnalysis analysis = aiAnalysisRepository.findById(analysisId)
                .orElseThrow(() -> new ResourceNotFoundException("AI analysis not found."));
        authService.verifyPatientMedicalAccess(analysis.getPatient().getId());
        return toAnalysisResponse(analysis);
    }

    @Transactional
    public ReportDtos.AiAnalysisResponse submitDoctorReview(Long analysisId, ReportDtos.DoctorReviewRequest request) {
        User current = authService.getCurrentUser();
        if (current.getRole() != Role.DOCTOR) {
            throw new ForbiddenException("Only Dr. Alisha (Doctor) can review AI medical summaries.");
        }
        if (request.getReviewStatus() == ReviewStatus.PENDING_REVIEW) {
            throw new ApiException("Please select REVIEWED, NEEDS_FURTHER_INVESTIGATION, or FOLLOW_UP_REQUIRED.", HttpStatus.BAD_REQUEST);
        }

        AiAnalysis analysis = aiAnalysisRepository.findById(analysisId)
                .orElseThrow(() -> new ResourceNotFoundException("AI analysis not found."));

        DoctorReview review = new DoctorReview();
        review.setAnalysis(analysis);
        review.setDoctor(current);
        review.setReviewStatus(request.getReviewStatus());
        review.setDoctorRemarks(request.getDoctorRemarks());
        doctorReviewRepository.save(review);

        analysis.setReviewStatus(request.getReviewStatus());
        analysis = aiAnalysisRepository.save(analysis);

        // Regenerate PDF so it includes the updated doctor review status and remarks
        pdfGenerationService.generateMedicalSummaryPdf(analysis.getId());

        return toAnalysisResponse(analysis);
    }

    public ReportDtos.MedicalReportResponse toReportResponse(MedicalReport r) {
        ReportDtos.MedicalReportResponse dto = new ReportDtos.MedicalReportResponse();
        dto.setId(r.getId());
        dto.setPatientId(r.getPatient().getId());
        dto.setPatientCode(r.getPatient().getPatientCode());
        dto.setPatientName(r.getPatient().getFullName());
        dto.setOriginalFilename(r.getOriginalFilename());
        dto.setFileType(r.getFileType());
        dto.setFileSize(r.getFileSize());
        dto.setReportCategory(r.getReportCategory());
        dto.setReportDate(r.getReportDate());
        dto.setExtractionMethod(r.getExtractionMethod());
        if (r.getExtractedText() != null) {
            dto.setExtractedTextPreview(r.getExtractedText().length() > 1500
                    ? r.getExtractedText().substring(0, 1500) + "..."
                    : r.getExtractedText());
        }
        dto.setOcrConfidenceNote(r.getOcrConfidenceNote());
        dto.setAnalysisStatus(r.getAnalysisStatus());
        dto.setBatchId(r.getBatchId());
        dto.setUploadedAt(r.getUploadedAt());
        dto.setExtractedTests(extractedDataRepository.findByReportId(r.getId())
                .stream().map(this::toExtractedDto).toList());
        return dto;
    }

    public ReportDtos.AiAnalysisResponse toAnalysisResponse(AiAnalysis a) {
        ReportDtos.AiAnalysisResponse dto = new ReportDtos.AiAnalysisResponse();
        dto.setId(a.getId());
        dto.setPatientId(a.getPatient().getId());
        dto.setPatientCode(a.getPatient().getPatientCode());
        dto.setPatientName(a.getPatient().getFullName());
        dto.setAnalysisCode(a.getAnalysisCode());
        dto.setAnalysisType(a.getAnalysisType());
        if (a.getReportIdsCsv() != null && !a.getReportIdsCsv().isBlank()) {
            dto.setReportIds(Arrays.stream(a.getReportIdsCsv().split(","))
                    .map(String::trim).filter(s -> !s.isEmpty()).map(Long::valueOf).toList());
        }
        dto.setReportNamesSummary(a.getReportNamesSummary());
        dto.setPatientInfoSection(a.getPatientInfoSection());
        dto.setReportsAnalyzedSection(a.getReportsAnalyzedSection());
        dto.setNormalFindingsSection(a.getNormalFindingsSection());
        dto.setAbnormalFindingsSection(a.getAbnormalFindingsSection());
        dto.setSimpleExplanationSection(a.getSimpleExplanationSection());
        dto.setHealthSuggestionsSection(a.getHealthSuggestionsSection());
        dto.setDoctorQuestionsSection(a.getDoctorQuestionsSection());
        dto.setAttentionLevel(a.getAttentionLevel());
        dto.setDisclaimerText(a.getDisclaimerText());
        dto.setReviewStatus(a.getReviewStatus());
        dto.setCreatedAt(a.getCreatedAt());

        if (a.getImportantResultsJson() != null && !a.getImportantResultsJson().isBlank()) {
            try {
                dto.setImportantResults(objectMapper.readValue(a.getImportantResultsJson(), new TypeReference<>() {}));
            } catch (Exception e) {
                dto.setImportantResults(List.of());
            }
        } else {
            dto.setImportantResults(List.of());
        }

        doctorReviewRepository.findTopByAnalysisIdOrderByReviewedAtDesc(a.getId()).ifPresent(rev -> {
            ReportDtos.DoctorReviewResponse revDto = new ReportDtos.DoctorReviewResponse();
            revDto.setId(rev.getId());
            revDto.setAnalysisId(a.getId());
            revDto.setDoctorName(rev.getDoctor().getFullName());
            revDto.setReviewStatus(rev.getReviewStatus());
            revDto.setDoctorRemarks(rev.getDoctorRemarks());
            revDto.setReviewedAt(rev.getReviewedAt());
            dto.setLatestReview(revDto);
        });

        pdfRepository.findByAnalysisId(a.getId()).ifPresent(pdf -> {
            dto.setPdfId(pdf.getId());
            dto.setPdfReportId(pdf.getPdfReportId());
        });

        return dto;
    }

    private ReportDtos.ExtractedTestItemDto toExtractedDto(ExtractedReportData d) {
        ReportDtos.ExtractedTestItemDto dto = new ReportDtos.ExtractedTestItemDto();
        dto.setId(d.getId());
        dto.setReportId(d.getReport().getId());
        dto.setTestName(d.getTestName());
        dto.setNormalizedTestName(d.getNormalizedTestName());
        dto.setMeasuredValue(d.getMeasuredValue());
        dto.setNumericValue(d.getNumericValue());
        dto.setUnit(d.getUnit());
        dto.setReferenceRange(d.getReferenceRange());
        dto.setStatus(d.getStatus());
        dto.setTestDate(d.getTestDate());
        dto.setNotes(d.getNotes());
        return dto;
    }

    private TestResultStatus parseTestStatus(String raw) {
        try {
            return TestResultStatus.valueOf(raw.trim().toUpperCase());
        } catch (Exception e) {
            return TestResultStatus.MANUAL_VERIFICATION;
        }
    }

    private LocalDate parseLocalDateOrFallback(String raw, LocalDate fallback) {
        if (raw != null && !raw.isBlank() && !"null".equalsIgnoreCase(raw)) {
            try {
                return LocalDate.parse(raw.trim());
            } catch (Exception ignored) {
            }
        }
        return fallback != null ? fallback : LocalDate.now();
    }
}
