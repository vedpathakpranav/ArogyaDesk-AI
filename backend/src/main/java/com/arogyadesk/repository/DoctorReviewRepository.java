package com.arogyadesk.repository;

import com.arogyadesk.entity.DoctorReview;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface DoctorReviewRepository extends JpaRepository<DoctorReview, Long> {
    Optional<DoctorReview> findTopByAnalysisIdOrderByReviewedAtDesc(Long analysisId);
    List<DoctorReview> findByAnalysisIdOrderByReviewedAtDesc(Long analysisId);
}
