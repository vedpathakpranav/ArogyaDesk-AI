package com.arogyadesk.repository;

import com.arogyadesk.entity.AiAnalysis;
import com.arogyadesk.entity.enums.ReviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface AiAnalysisRepository extends JpaRepository<AiAnalysis, Long> {
    List<AiAnalysis> findByPatientIdOrderByCreatedAtDesc(Long patientId);
    List<AiAnalysis> findAllByOrderByCreatedAtDesc();
    List<AiAnalysis> findTop10ByOrderByCreatedAtDesc();
    List<AiAnalysis> findByReviewStatusOrderByCreatedAtDesc(ReviewStatus reviewStatus);
    long countByReviewStatus(ReviewStatus reviewStatus);
    Optional<AiAnalysis> findByAnalysisCode(String analysisCode);
}
