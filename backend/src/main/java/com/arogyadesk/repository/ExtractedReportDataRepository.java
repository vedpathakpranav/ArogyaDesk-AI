package com.arogyadesk.repository;

import com.arogyadesk.entity.ExtractedReportData;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ExtractedReportDataRepository extends JpaRepository<ExtractedReportData, Long> {
    List<ExtractedReportData> findByReportId(Long reportId);
    List<ExtractedReportData> findByPatientIdOrderByTestDateAscCreatedAtAsc(Long patientId);
    List<ExtractedReportData> findByReportIdIn(List<Long> reportIds);
    void deleteByReportId(Long reportId);
}
