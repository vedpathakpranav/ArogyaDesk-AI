package com.arogyadesk.repository;

import com.arogyadesk.entity.MedicalReport;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MedicalReportRepository extends JpaRepository<MedicalReport, Long> {
    List<MedicalReport> findByPatientIdOrderByUploadedAtDesc(Long patientId);
    List<MedicalReport> findTop10ByOrderByUploadedAtDesc();
    List<MedicalReport> findByIdInAndPatientId(List<Long> ids, Long patientId);
}
