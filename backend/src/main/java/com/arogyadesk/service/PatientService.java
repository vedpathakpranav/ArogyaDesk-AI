package com.arogyadesk.service;

import com.arogyadesk.dto.PatientDtos;
import com.arogyadesk.entity.Patient;
import com.arogyadesk.entity.User;
import com.arogyadesk.entity.enums.Role;
import com.arogyadesk.exception.ApiException;
import com.arogyadesk.exception.ForbiddenException;
import com.arogyadesk.exception.ResourceNotFoundException;
import com.arogyadesk.repository.PatientRepository;
import com.arogyadesk.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthService authService;

    public PatientService(
            PatientRepository patientRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            AuthService authService) {
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.authService = authService;
    }

    @Transactional
    public PatientDtos.PatientResponse registerPatientByStaff(PatientDtos.PatientRequest request) {
        User current = authService.getCurrentUser();
        if (current.getRole() != Role.DOCTOR && current.getRole() != Role.RECEPTIONIST) {
            throw new ForbiddenException("Only Doctor or Receptionist can register patients.");
        }

        User linkedUser = null;
        if (request.getUsername() != null && !request.getUsername().isBlank()) {
            String username = request.getUsername().trim();
            if (userRepository.existsByUsername(username)) {
                throw new ApiException("Username already exists.", HttpStatus.CONFLICT);
            }
            String rawPassword = (request.getPassword() != null && !request.getPassword().isBlank())
                    ? request.getPassword()
                    : "Patient@123";

            if (request.getEmail() != null && !request.getEmail().isBlank()
                    && userRepository.existsByEmail(request.getEmail().trim())) {
                throw new ApiException("Email already exists.", HttpStatus.CONFLICT);
            }

            linkedUser = new User();
            linkedUser.setUsername(username);
            linkedUser.setPassword(passwordEncoder.encode(rawPassword));
            linkedUser.setFullName(request.getFullName().trim());
            linkedUser.setEmail(request.getEmail() != null && !request.getEmail().isBlank() ? request.getEmail().trim() : null);
            linkedUser.setPhone(request.getPhone());
            linkedUser.setRole(Role.PATIENT);
            linkedUser.setActive(true);
            linkedUser = userRepository.save(linkedUser);
        }

        Patient patient = new Patient();
        patient.setUser(linkedUser);
        patient.setPatientCode(authService.generateUniquePatientCode());
        applyFields(patient, request);
        patient = patientRepository.save(patient);
        return toResponse(patient);
    }

    @Transactional(readOnly = true)
    public List<PatientDtos.PatientResponse> getAllPatients(String query) {
        User current = authService.getCurrentUser();
        if (current.getRole() == Role.PATIENT) {
            Patient own = authService.getCurrentPatient();
            return List.of(toResponse(own));
        }
        List<Patient> list = (query != null && !query.isBlank())
                ? patientRepository.searchPatients(query.trim())
                : patientRepository.findAll();
        return list.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public PatientDtos.PatientResponse getPatientById(Long id) {
        User current = authService.getCurrentUser();
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with ID: " + id));
        if (current.getRole() == Role.PATIENT) {
            Patient own = authService.getCurrentPatient();
            if (!own.getId().equals(patient.getId())) {
                throw new ForbiddenException("You can only view your own patient profile.");
            }
        }
        return toResponse(patient);
    }

    @Transactional
    public PatientDtos.PatientResponse updatePatient(Long id, PatientDtos.PatientRequest request) {
        User current = authService.getCurrentUser();
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Patient not found with ID: " + id));

        if (current.getRole() == Role.PATIENT) {
            Patient own = authService.getCurrentPatient();
            if (!own.getId().equals(patient.getId())) {
                throw new ForbiddenException("You can only update your own profile.");
            }
        }

        applyFields(patient, request);
        if (patient.getUser() != null) {
            User linked = patient.getUser();
            linked.setFullName(patient.getFullName());
            linked.setPhone(patient.getPhone());
            userRepository.save(linked);
        }
        patient = patientRepository.save(patient);
        return toResponse(patient);
    }

    private void applyFields(Patient patient, PatientDtos.PatientRequest req) {
        patient.setFullName(req.getFullName().trim());
        patient.setAge(req.getAge());
        patient.setGender(req.getGender());
        patient.setBloodGroup(req.getBloodGroup());
        patient.setPhone(req.getPhone());
        patient.setEmail(req.getEmail() != null && !req.getEmail().isBlank() ? req.getEmail().trim() : null);
        patient.setAddress(req.getAddress());
        patient.setEmergencyContact(req.getEmergencyContact());
        patient.setMedicalHistory(req.getMedicalHistory());
        patient.setAllergies(req.getAllergies());
    }

    public PatientDtos.PatientResponse toResponse(Patient patient) {
        PatientDtos.PatientResponse dto = new PatientDtos.PatientResponse();
        dto.setId(patient.getId());
        if (patient.getUser() != null) {
            dto.setUserId(patient.getUser().getId());
            dto.setUsername(patient.getUser().getUsername());
        }
        dto.setPatientCode(patient.getPatientCode());
        dto.setFullName(patient.getFullName());
        dto.setAge(patient.getAge());
        dto.setGender(patient.getGender());
        dto.setBloodGroup(patient.getBloodGroup());
        dto.setPhone(patient.getPhone());
        dto.setEmail(patient.getEmail());
        dto.setAddress(patient.getAddress());
        dto.setEmergencyContact(patient.getEmergencyContact());
        dto.setMedicalHistory(patient.getMedicalHistory());
        dto.setAllergies(patient.getAllergies());
        dto.setCreatedAt(patient.getCreatedAt());
        return dto;
    }
}
