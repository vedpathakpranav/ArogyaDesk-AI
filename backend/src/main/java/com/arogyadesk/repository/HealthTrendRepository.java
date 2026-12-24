package com.arogyadesk.repository;

import com.arogyadesk.entity.HealthTrend;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface HealthTrendRepository extends JpaRepository<HealthTrend, Long> {
    List<HealthTrend> findByPatientIdOrderByLatestDateDescIdDesc(Long patientId);
    void deleteByPatientId(Long patientId);
}
