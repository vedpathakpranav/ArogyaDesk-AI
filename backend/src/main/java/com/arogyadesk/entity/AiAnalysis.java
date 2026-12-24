package com.arogyadesk.entity;

import com.arogyadesk.entity.enums.AnalysisType;
import com.arogyadesk.entity.enums.ReviewStatus;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "ai_analyses")
public class AiAnalysis {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @Column(name = "analysis_code", nullable = false, unique = true, length = 40)
    private String analysisCode;

    @Enumerated(EnumType.STRING)
    @Column(name = "analysis_type", nullable = false, length = 20)
    private AnalysisType analysisType;

    @Column(name = "report_ids_csv", nullable = false, length = 500)
    private String reportIdsCsv;

    @Column(name = "report_names_summary", columnDefinition = "TEXT")
    private String reportNamesSummary;

    @Column(name = "patient_info_section", columnDefinition = "TEXT")
    private String patientInfoSection;

    @Column(name = "reports_analyzed_section", columnDefinition = "TEXT")
    private String reportsAnalyzedSection;

    @Lob
    @Column(name = "important_results_json", columnDefinition = "LONGTEXT")
    private String importantResultsJson;

    @Lob
    @Column(name = "normal_findings_section", columnDefinition = "LONGTEXT")
    private String normalFindingsSection;

    @Lob
    @Column(name = "abnormal_findings_section", columnDefinition = "LONGTEXT")
    private String abnormalFindingsSection;

    @Lob
    @Column(name = "simple_explanation_section", columnDefinition = "LONGTEXT")
    private String simpleExplanationSection;

    @Lob
    @Column(name = "health_suggestions_section", columnDefinition = "LONGTEXT")
    private String healthSuggestionsSection;

    @Lob
    @Column(name = "doctor_questions_section", columnDefinition = "LONGTEXT")
    private String doctorQuestionsSection;

    @Column(name = "attention_level", length = 50)
    private String attentionLevel;

    @Column(name = "disclaimer_text", nullable = false, columnDefinition = "TEXT")
    private String disclaimerText;

    @Lob
    @Column(name = "full_structured_json", columnDefinition = "LONGTEXT")
    private String fullStructuredJson;

    @Enumerated(EnumType.STRING)
    @Column(name = "review_status", nullable = false, length = 40)
    private ReviewStatus reviewStatus = ReviewStatus.PENDING_REVIEW;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.reviewStatus == null) {
            this.reviewStatus = ReviewStatus.PENDING_REVIEW;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }

    public String getAnalysisCode() { return analysisCode; }
    public void setAnalysisCode(String analysisCode) { this.analysisCode = analysisCode; }

    public AnalysisType getAnalysisType() { return analysisType; }
    public void setAnalysisType(AnalysisType analysisType) { this.analysisType = analysisType; }

    public String getReportIdsCsv() { return reportIdsCsv; }
    public void setReportIdsCsv(String reportIdsCsv) { this.reportIdsCsv = reportIdsCsv; }

    public String getReportNamesSummary() { return reportNamesSummary; }
    public void setReportNamesSummary(String reportNamesSummary) { this.reportNamesSummary = reportNamesSummary; }

    public String getPatientInfoSection() { return patientInfoSection; }
    public void setPatientInfoSection(String patientInfoSection) { this.patientInfoSection = patientInfoSection; }

    public String getReportsAnalyzedSection() { return reportsAnalyzedSection; }
    public void setReportsAnalyzedSection(String reportsAnalyzedSection) { this.reportsAnalyzedSection = reportsAnalyzedSection; }

    public String getImportantResultsJson() { return importantResultsJson; }
    public void setImportantResultsJson(String importantResultsJson) { this.importantResultsJson = importantResultsJson; }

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

    public String getFullStructuredJson() { return fullStructuredJson; }
    public void setFullStructuredJson(String fullStructuredJson) { this.fullStructuredJson = fullStructuredJson; }

    public ReviewStatus getReviewStatus() { return reviewStatus; }
    public void setReviewStatus(ReviewStatus reviewStatus) { this.reviewStatus = reviewStatus; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
