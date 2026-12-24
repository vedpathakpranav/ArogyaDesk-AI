package com.arogyadesk.service;

import com.arogyadesk.dto.AppointmentDtos;
import com.arogyadesk.entity.Appointment;
import com.arogyadesk.entity.Patient;
import com.arogyadesk.entity.User;
import com.arogyadesk.entity.enums.AppointmentStatus;
import com.arogyadesk.entity.enums.Role;
import com.arogyadesk.exception.ApiException;
import com.arogyadesk.exception.ForbiddenException;
import com.arogyadesk.exception.ResourceNotFoundException;
import com.arogyadesk.repository.AppointmentRepository;
import com.arogyadesk.repository.PatientRepository;
import com.arogyadesk.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class AppointmentService {

    private static final List<AppointmentStatus> ACTIVE_SLOT_STATUSES =
            List.of(AppointmentStatus.PENDING, AppointmentStatus.CONFIRMED);

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final AuthService authService;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            PatientRepository patientRepository,
            UserRepository userRepository,
            AuthService authService) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.authService = authService;
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse createAppointment(AppointmentDtos.AppointmentRequest request) {
        User current = authService.getCurrentUser();
        Patient patient;
        if (current.getRole() == Role.PATIENT) {
            patient = authService.getCurrentPatient();
        } else {
            if (request.getPatientId() == null) {
                throw new ApiException("Patient ID is required.", HttpStatus.BAD_REQUEST);
            }
            patient = patientRepository.findById(request.getPatientId())
                    .orElseThrow(() -> new ResourceNotFoundException("Patient not found."));
        }

        User doctor = resolveDoctor(request.getDoctorId());

        boolean conflict = appointmentRepository.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusIn(
                doctor.getId(), request.getAppointmentDate(), request.getAppointmentTime(), ACTIVE_SLOT_STATUSES);
        if (conflict) {
            throw new ApiException("This time slot is already booked with " + doctor.getFullName() + ". Please select another time.", HttpStatus.CONFLICT);
        }

        Appointment appt = new Appointment();
        appt.setPatient(patient);
        appt.setDoctor(doctor);
        appt.setAppointmentDate(request.getAppointmentDate());
        appt.setAppointmentTime(request.getAppointmentTime());
        appt.setReason(request.getReason().trim());
        appt.setNotes(request.getNotes());
        appt.setStatus(AppointmentStatus.PENDING);
        appt.setCreatedBy(current);

        appt = appointmentRepository.save(appt);
        return toResponse(appt);
    }

    @Transactional(readOnly = true)
    public List<AppointmentDtos.AppointmentResponse> getAppointments(LocalDate date) {
        User current = authService.getCurrentUser();
        if (current.getRole() == Role.PATIENT) {
            Patient own = authService.getCurrentPatient();
            return appointmentRepository.findByPatientIdOrderByAppointmentDateDescAppointmentTimeDesc(own.getId())
                    .stream().map(this::toResponse).toList();
        }
        List<Appointment> list = (date != null)
                ? appointmentRepository.findByAppointmentDateOrderByAppointmentTimeAsc(date)
                : appointmentRepository.findAllByOrderByAppointmentDateDescAppointmentTimeDesc();
        return list.stream().map(this::toResponse).toList();
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse updateAppointment(Long id, AppointmentDtos.AppointmentRequest request) {
        User current = authService.getCurrentUser();
        Appointment appt = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found."));

        if (current.getRole() == Role.PATIENT) {
            Patient own = authService.getCurrentPatient();
            if (!appt.getPatient().getId().equals(own.getId())) {
                throw new ForbiddenException("You can only modify your own appointments.");
            }
        }

        User doctor = request.getDoctorId() != null ? resolveDoctor(request.getDoctorId()) : appt.getDoctor();

        boolean conflict = appointmentRepository.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusInAndIdNot(
                doctor.getId(), request.getAppointmentDate(), request.getAppointmentTime(), ACTIVE_SLOT_STATUSES, appt.getId());
        if (conflict) {
            throw new ApiException("Selected time slot is already booked with " + doctor.getFullName(), HttpStatus.CONFLICT);
        }

        appt.setDoctor(doctor);
        appt.setAppointmentDate(request.getAppointmentDate());
        appt.setAppointmentTime(request.getAppointmentTime());
        appt.setReason(request.getReason().trim());
        appt.setNotes(request.getNotes());
        appt = appointmentRepository.save(appt);
        return toResponse(appt);
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse updateStatus(Long id, AppointmentDtos.AppointmentStatusRequest request) {
        User current = authService.getCurrentUser();
        Appointment appt = appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found."));

        if (current.getRole() == Role.PATIENT) {
            Patient own = authService.getCurrentPatient();
            if (!appt.getPatient().getId().equals(own.getId())) {
                throw new ForbiddenException("Access denied.");
            }
            if (request.getStatus() != AppointmentStatus.CANCELLED) {
                throw new ForbiddenException("Patients can only cancel their appointments.");
            }
        }

        appt.setStatus(request.getStatus());
        if (request.getNotes() != null) {
            appt.setNotes(request.getNotes());
        }
        appt = appointmentRepository.save(appt);
        return toResponse(appt);
    }

    @Transactional
    public AppointmentDtos.AppointmentResponse cancelAppointment(Long id) {
        AppointmentDtos.AppointmentStatusRequest req = new AppointmentDtos.AppointmentStatusRequest();
        req.setStatus(AppointmentStatus.CANCELLED);
        return updateStatus(id, req);
    }

    private User resolveDoctor(Long doctorId) {
        if (doctorId != null) {
            User doc = userRepository.findById(doctorId)
                    .orElseThrow(() -> new ResourceNotFoundException("Doctor not found."));
            if (doc.getRole() != Role.DOCTOR) {
                throw new ApiException("Selected user is not a doctor.", HttpStatus.BAD_REQUEST);
            }
            return doc;
        }
        return userRepository.findByRole(Role.DOCTOR).stream().findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("No doctor registered in clinic."));
    }

    public AppointmentDtos.AppointmentResponse toResponse(Appointment appt) {
        AppointmentDtos.AppointmentResponse dto = new AppointmentDtos.AppointmentResponse();
        dto.setId(appt.getId());
        dto.setPatientId(appt.getPatient().getId());
        dto.setPatientCode(appt.getPatient().getPatientCode());
        dto.setPatientName(appt.getPatient().getFullName());
        dto.setDoctorId(appt.getDoctor().getId());
        dto.setDoctorName(appt.getDoctor().getFullName());
        dto.setAppointmentDate(appt.getAppointmentDate());
        dto.setAppointmentTime(appt.getAppointmentTime());
        dto.setReason(appt.getReason());
        dto.setStatus(appt.getStatus());
        dto.setNotes(appt.getNotes());
        dto.setCreatedAt(appt.getCreatedAt());
        return dto;
    }
}
