package com.arogyadesk.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public class TrendDtos {

    public static class HealthTrendResponse {
        private Long id;
        private String testName;
        private Double previousValue;
        private Double latestValue;
        private String unit;
        private Double differenceValue;
        private String changeDirection;
        private String referenceRange;
        private LocalDate previousDate;
        private LocalDate latestDate;
        private String explanation;
        private List<HealthTrendHistoryPoint> history;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getTestName() { return testName; }
        public void setTestName(String testName) { this.testName = testName; }
        public Double getPreviousValue() { return previousValue; }
        public void setPreviousValue(Double previousValue) { this.previousValue = previousValue; }
        public Double getLatestValue() { return latestValue; }
        public void setLatestValue(Double latestValue) { this.latestValue = latestValue; }
        public String getUnit() { return unit; }
        public void setUnit(String unit) { this.unit = unit; }
        public Double getDifferenceValue() { return differenceValue; }
        public void setDifferenceValue(Double differenceValue) { this.differenceValue = differenceValue; }
        public String getChangeDirection() { return changeDirection; }
        public void setChangeDirection(String changeDirection) { this.changeDirection = changeDirection; }
        public String getReferenceRange() { return referenceRange; }
        public void setReferenceRange(String referenceRange) { this.referenceRange = referenceRange; }
        public LocalDate getPreviousDate() { return previousDate; }
        public void setPreviousDate(LocalDate previousDate) { this.previousDate = previousDate; }
        public LocalDate getLatestDate() { return latestDate; }
        public void setLatestDate(LocalDate latestDate) { this.latestDate = latestDate; }
        public String getExplanation() { return explanation; }
        public void setExplanation(String explanation) { this.explanation = explanation; }
        public List<HealthTrendHistoryPoint> getHistory() { return history; }
        public void setHistory(List<HealthTrendHistoryPoint> history) { this.history = history; }
    }

    public static class HealthTrendHistoryPoint {
        private String dateLabel;
        private Double value;
        private String unit;
        private String status;

        public String getDateLabel() { return dateLabel; }
        public void setDateLabel(String dateLabel) { this.dateLabel = dateLabel; }
        public Double getValue() { return value; }
        public void setValue(Double value) { this.value = value; }
        public String getUnit() { return unit; }
        public void setUnit(String unit) { this.unit = unit; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
    }

    public static class GeneratedPdfResponse {
        private Long id;
        private Long patientId;
        private String patientName;
        private String patientCode;
        private Long analysisId;
        private String analysisCode;
        private String pdfReportId;
        private String fileName;
        private LocalDateTime generatedAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getPatientId() { return patientId; }
        public void setPatientId(Long patientId) { this.patientId = patientId; }
        public String getPatientName() { return patientName; }
        public void setPatientName(String patientName) { this.patientName = patientName; }
        public String getPatientCode() { return patientCode; }
        public void setPatientCode(String patientCode) { this.patientCode = patientCode; }
        public Long getAnalysisId() { return analysisId; }
        public void setAnalysisId(Long analysisId) { this.analysisId = analysisId; }
        public String getAnalysisCode() { return analysisCode; }
        public void setAnalysisCode(String analysisCode) { this.analysisCode = analysisCode; }
        public String getPdfReportId() { return pdfReportId; }
        public void setPdfReportId(String pdfReportId) { this.pdfReportId = pdfReportId; }
        public String getFileName() { return fileName; }
        public void setFileName(String fileName) { this.fileName = fileName; }
        public LocalDateTime getGeneratedAt() { return generatedAt; }
        public void setGeneratedAt(LocalDateTime generatedAt) { this.generatedAt = generatedAt; }
    }
}
