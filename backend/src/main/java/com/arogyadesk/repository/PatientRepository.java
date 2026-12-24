package com.arogyadesk.repository;

import com.arogyadesk.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    Optional<Patient> findByUserId(Long userId);
    Optional<Patient> findByPatientCode(String patientCode);
    boolean existsByPatientCode(String patientCode);

    @Query("SELECT p FROM Patient p WHERE LOWER(p.fullName) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(p.patientCode) LIKE LOWER(CONCAT('%', :q, '%')) " +
           "OR LOWER(p.phone) LIKE LOWER(CONCAT('%', :q, '%'))")
    List<Patient> searchPatients(@Param("q") String query);

    List<Patient> findTop10ByOrderByCreatedAtDesc();
}
