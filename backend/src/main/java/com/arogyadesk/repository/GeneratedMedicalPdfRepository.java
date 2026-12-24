package com.arogyadesk.repository;

import com.arogyadesk.entity.GeneratedMedicalPdf;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface GeneratedMedicalPdfRepository extends JpaRepository<GeneratedMedicalPdf, Long> {
    List<GeneratedMedicalPdf> findByPatientIdOrderByGeneratedAtDesc(Long patientId);
    List<GeneratedMedicalPdf> findAllByOrderByGeneratedAtDesc();
    Optional<GeneratedMedicalPdf> findByAnalysisId(Long analysisId);
    Optional<GeneratedMedicalPdf> findByPdfReportId(String pdfReportId);
}
