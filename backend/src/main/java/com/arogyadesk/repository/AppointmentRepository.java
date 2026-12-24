package com.arogyadesk.repository;

import com.arogyadesk.entity.Appointment;
import com.arogyadesk.entity.enums.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findByPatientIdOrderByAppointmentDateDescAppointmentTimeDesc(Long patientId);
    List<Appointment> findByAppointmentDateOrderByAppointmentTimeAsc(LocalDate date);
    List<Appointment> findAllByOrderByAppointmentDateDescAppointmentTimeDesc();
    long countByAppointmentDate(LocalDate date);
    long countByStatus(AppointmentStatus status);

    boolean existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusIn(
            Long doctorId, LocalDate date, LocalTime time, Collection<AppointmentStatus> activeStatuses);

    boolean existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusInAndIdNot(
            Long doctorId, LocalDate date, LocalTime time, Collection<AppointmentStatus> activeStatuses, Long id);
}
