package com.arogyadesk.entity;

import com.arogyadesk.entity.enums.TestResultStatus;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "extracted_report_data")
public class ExtractedReportData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "report_id", nullable = false)
    private MedicalReport report;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "patient_id", nullable = false)
    private Patient patient;

    @Column(name = "test_name", nullable = false, length = 150)
    private String testName;

    @Column(name = "normalized_test_name", length = 150)
    private String normalizedTestName;

    @Column(name = "measured_value", length = 100)
    private String measuredValue;

    @Column(name = "numeric_value")
    private Double numericValue;

    @Column(length = 50)
    private String unit;

    @Column(name = "reference_range", length = 150)
    private String referenceRange;

    @Column(name = "ref_low")
    private Double refLow;

    @Column(name = "ref_high")
    private Double refHigh;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private TestResultStatus status = TestResultStatus.NORMAL;

    @Column(name = "test_date")
    private LocalDate testDate;

    @Column(length = 500)
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = TestResultStatus.NORMAL;
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public MedicalReport getReport() { return report; }
    public void setReport(MedicalReport report) { this.report = report; }

    public Patient getPatient() { return patient; }
    public void setPatient(Patient patient) { this.patient = patient; }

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

    public Double getRefLow() { return refLow; }
    public void setRefLow(Double refLow) { this.refLow = refLow; }

    public Double getRefHigh() { return refHigh; }
    public void setRefHigh(Double refHigh) { this.refHigh = refHigh; }

    public TestResultStatus getStatus() { return status; }
    public void setStatus(TestResultStatus status) { this.status = status; }

    public LocalDate getTestDate() { return testDate; }
    public void setTestDate(LocalDate testDate) { this.testDate = testDate; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
