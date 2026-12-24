package com.arogyadesk.dto;

import com.arogyadesk.entity.enums.AnalysisType;
import com.arogyadesk.entity.enums.ReportAnalysisStatus;
import com.arogyadesk.entity.enums.ReviewStatus;
import com.arogyadesk.entity.enums.TestResultStatus;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class ReportDtos {

    public static class MedicalReportResponse {
        private Long id;
        private Long patientId;
        private String patientCode;
        private String patientName;
        private String originalFilename;
        private String fileType;
        private Long fileSize;
        private String reportCategory;
        private LocalDate reportDate;
        private String extractionMethod;
        private String extractedTextPreview;
        private String ocrConfidenceNote;
        private ReportAnalysisStatus analysisStatus;
        private String batchId;
        private LocalDateTime uploadedAt;
        private List<ExtractedTestItemDto> extractedTests;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getPatientId() { return patientId; }
        public void setPatientId(Long patientId) { this.patientId = patientId; }
        public String getPatientCode() { return patientCode; }
        public void setPatientCode(String patientCode) { this.patientCode = patientCode; }
        public String getPatientName() { return patientName; }
        public void setPatientName(String patientName) { this.patientName = patientName; }
        public String getOriginalFilename() { return originalFilename; }
        public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
        public String getFileType() { return fileType; }
        public void setFileType(String fileType) { this.fileType = fileType; }
        public Long getFileSize() { return fileSize; }
        public void setFileSize(Long fileSize) { this.fileSize = fileSize; }
        public String getReportCategory() { return reportCategory; }
        public void setReportCategory(String reportCategory) { this.reportCategory = reportCategory; }
        public LocalDate getReportDate() { return reportDate; }
        public void setReportDate(LocalDate reportDate) { this.reportDate = reportDate; }
        public String getExtractionMethod() { return extractionMethod; }
        public void setExtractionMethod(String extractionMethod) { this.extractionMethod = extractionMethod; }
        public String getExtractedTextPreview() { return extractedTextPreview; }
        public void setExtractedTextPreview(String extractedTextPreview) { this.extractedTextPreview = extractedTextPreview; }
        public String getOcrConfidenceNote() { return ocrConfidenceNote; }
        public void setOcrConfidenceNote(String ocrConfidenceNote) { this.ocrConfidenceNote = ocrConfidenceNote; }
        public ReportAnalysisStatus getAnalysisStatus() { return analysisStatus; }
        public void setAnalysisStatus(ReportAnalysisStatus analysisStatus) { this.analysisStatus = analysisStatus; }
        public String getBatchId() { return batchId; }
        public void setBatchId(String batchId) { this.batchId = batchId; }
        public LocalDateTime getUploadedAt() { return uploadedAt; }
        public void setUploadedAt(LocalDateTime uploadedAt) { this.uploadedAt = uploadedAt; }
        public List<ExtractedTestItemDto> getExtractedTests() { return extractedTests; }
        public void setExtractedTests(List<ExtractedTestItemDto> extractedTests) { this.extractedTests = extractedTests; }
    }

    public static class ExtractedTestItemDto {
        private Long id;
        private Long reportId;
        private String testName;
        private String normalizedTestName;
        private String measuredValue;
        private Double numericValue;
        private String unit;
        private String referenceRange;
        private TestResultStatus status;
        private LocalDate testDate;
        private String notes;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getReportId() { return reportId; }
        public void setReportId(Long reportId) { this.reportId = reportId; }
        public String getTestName() { return testName; }
        public void setTestName(String testName) { this.testName = testName; }
        public String getNormalizedTestName() { return normalizedTestName; }
        public void setNormalizedTestName(String normalizedTestName) { this.normalizedTestName = normalizedTestName; }
        public String getMeasuredValue() { return measuredValue; }
        public void setMeasuredValue(String measuredValue) { this.measuredValue = measuredValue; }
        public Double getNumericValue() { return numericValue; }
        public void setNumericValue(Double numericValue) { this.numericValue = numericValue; }
        public String getUnit() { return unit; }
        public void setUnit(String unit) { this.unit = unit; }
        public String getReferenceRange() { return referenceRange; }
        public void setReferenceRange(String referenceRange) { this.referenceRange = referenceRange; }
        public TestResultStatus getStatus() { return status; }
        public void setStatus(TestResultStatus status) { this.status = status; }
        public LocalDate getTestDate() { return testDate; }
        public void setTestDate(LocalDate testDate) { this.testDate = testDate; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class AnalyzeReportsRequest {
        @NotEmpty(message = "At least one report ID is required")
        private List<Long> reportIds;

        public List<Long> getReportIds() { return reportIds; }
        public void setReportIds(List<Long> reportIds) { this.reportIds = reportIds; }
    }

    public static class AiAnalysisResponse {
        private Long id;
        private Long patientId;
        private String patientCode;
        private String patientName;
        private String analysisCode;
        private AnalysisType analysisType;
        private List<Long> reportIds;
        private String reportNamesSummary;
        private String patientInfoSection;
        private String reportsAnalyzedSection;
        private List<ExtractedTestItemDto> importantResults;
        private String normalFindingsSection;
        private String abnormalFindingsSection;
        private String simpleExplanationSection;
        private String healthSuggestionsSection;
        private String doctorQuestionsSection;
        private String attentionLevel;
        private String disclaimerText;
        private ReviewStatus reviewStatus;
        private DoctorReviewResponse latestReview;
        private Long pdfId;
        private String pdfReportId;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getPatientId() { return patientId; }
        public void setPatientId(Long patientId) { this.patientId = patientId; }
        public String getPatientCode() { return patientCode; }
        public void setPatientCode(String patientCode) { this.patientCode = patientCode; }
        public String getPatientName() { return patientName; }
        public void setPatientName(String patientName) { this.patientName = patientName; }
        public String getAnalysisCode() { return analysisCode; }
        public void setAnalysisCode(String analysisCode) { this.analysisCode = analysisCode; }
        public AnalysisType getAnalysisType() { return analysisType; }
        public void setAnalysisType(AnalysisType analysisType) { this.analysisType = analysisType; }
        public List<Long> getReportIds() { return reportIds; }
        public void setReportIds(List<Long> reportIds) { this.reportIds = reportIds; }
        public String getReportNamesSummary() { return reportNamesSummary; }
        public void setReportNamesSummary(String reportNamesSummary) { this.reportNamesSummary = reportNamesSummary; }
        public String getPatientInfoSection() { return patientInfoSection; }
        public void setPatientInfoSection(String patientInfoSection) { this.patientInfoSection = patientInfoSection; }
        public String getReportsAnalyzedSection() { return reportsAnalyzedSection; }
        public void setReportsAnalyzedSection(String reportsAnalyzedSection) { this.reportsAnalyzedSection = reportsAnalyzedSection; }
        public List<ExtractedTestItemDto> getImportantResults() { return importantResults; }
        public void setImportantResults(List<ExtractedTestItemDto> importantResults) { this.importantResults = importantResults; }
        public String getNormalFindingsSection() { return normalFindingsSection; }
        public void setNormalFindingsSection(String normalFindingsSection) { this.normalFindingsSection = normalFindingsSection; }
        public String getAbnormalFindingsSection() { return abnormalFindingsSection; }
        public void setAbnormalFindingsSection(String abnormalFindingsSection) { this.abnormalFindingsSection = abnormalFindingsSection; }
        public String getSimpleExplanationSection() { return simpleExplanationSection; }
        public void setSimpleExplanationSection(String simpleExplanationSection) { this.simpleExplanationSection = simpleExplanationSection; }
        public String getHealthSuggestionsSection() { return healthSuggestionsSection; }
        public void setHealthSuggestionsSection(String healthSuggestionsSection) { this.healthSuggestionsSection = healthSuggestionsSection; }
        public String getDoctorQuestionsSection() { return doctorQuestionsSection; }
        public void setDoctorQuestionsSection(String doctorQuestionsSection) { this.doctorQuestionsSection = doctorQuestionsSection; }
        public String getAttentionLevel() { return attentionLevel; }
        public void setAttentionLevel(String attentionLevel) { this.attentionLevel = attentionLevel; }
        public String getDisclaimerText() { return disclaimerText; }
        public void setDisclaimerText(String disclaimerText) { this.disclaimerText = disclaimerText; }
        public ReviewStatus getReviewStatus() { return reviewStatus; }
        public void setReviewStatus(ReviewStatus reviewStatus) { this.reviewStatus = reviewStatus; }
        public DoctorReviewResponse getLatestReview() { return latestReview; }
        public void setLatestReview(DoctorReviewResponse latestReview) { this.latestReview = latestReview; }
        public Long getPdfId() { return pdfId; }
        public void setPdfId(Long pdfId) { this.pdfId = pdfId; }
        public String getPdfReportId() { return pdfReportId; }
        public void setPdfReportId(String pdfReportId) { this.pdfReportId = pdfReportId; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class DoctorReviewRequest {
        @NotNull(message = "Review status is required")
        private ReviewStatus reviewStatus;
        private String doctorRemarks;

        public ReviewStatus getReviewStatus() { return reviewStatus; }
        public void setReviewStatus(ReviewStatus reviewStatus) { this.reviewStatus = reviewStatus; }
        public String getDoctorRemarks() { return doctorRemarks; }
        public void setDoctorRemarks(String doctorRemarks) { this.doctorRemarks = doctorRemarks; }
    }

    public static class DoctorReviewResponse {
        private Long id;
        private Long analysisId;
        private String doctorName;
        private ReviewStatus reviewStatus;
        private String doctorRemarks;
        private LocalDateTime reviewedAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getAnalysisId() { return analysisId; }
        public void setAnalysisId(Long analysisId) { this.analysisId = analysisId; }
        public String getDoctorName() { return doctorName; }
        public void setDoctorName(String doctorName) { this.doctorName = doctorName; }
        public ReviewStatus getReviewStatus() { return reviewStatus; }
        public void setReviewStatus(ReviewStatus reviewStatus) { this.reviewStatus = reviewStatus; }
        public String getDoctorRemarks() { return doctorRemarks; }
        public void setDoctorRemarks(String doctorRemarks) { this.doctorRemarks = doctorRemarks; }
        public LocalDateTime getReviewedAt() { return reviewedAt; }
        public void setReviewedAt(LocalDateTime reviewedAt) { this.reviewedAt = reviewedAt; }
    }
}
