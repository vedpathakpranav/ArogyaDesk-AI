package com.arogyadesk.service;

import com.arogyadesk.dto.AuthDtos;
import com.arogyadesk.entity.Patient;
import com.arogyadesk.entity.User;
import com.arogyadesk.entity.enums.Role;
import com.arogyadesk.exception.ApiException;
import com.arogyadesk.exception.ForbiddenException;
import com.arogyadesk.exception.ResourceNotFoundException;
import com.arogyadesk.repository.PatientRepository;
import com.arogyadesk.repository.UserRepository;
import com.arogyadesk.security.JwtUtil;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;

    public AuthService(
            UserRepository userRepository,
            PatientRepository patientRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtUtil = jwtUtil;
    }

    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getUsername().trim(), request.getPassword())
        );

        User user = userRepository.findByUsername(request.getUsername().trim())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (!Boolean.TRUE.equals(user.getActive())) {
            throw new ForbiddenException("Account is deactivated. Please contact Alisha Clinic.");
        }

        return buildAuthResponse(user);
    }

    @Transactional
    public AuthDtos.AuthResponse registerPatient(AuthDtos.RegisterPatientRequest request) {
        String username = request.getUsername().trim();
        if (userRepository.existsByUsername(username)) {
            throw new ApiException("Username is already taken.", HttpStatus.CONFLICT);
        }
        if (request.getEmail() != null && !request.getEmail().isBlank()
                && userRepository.existsByEmail(request.getEmail().trim())) {
            throw new ApiException("Email is already registered.", HttpStatus.CONFLICT);
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setFullName(request.getFullName().trim());
        user.setEmail(request.getEmail() != null && !request.getEmail().isBlank() ? request.getEmail().trim() : null);
        user.setPhone(request.getPhone());
        user.setRole(Role.PATIENT);
        user.setActive(true);
        user = userRepository.save(user);

        Patient patient = new Patient();
        patient.setUser(user);
        patient.setPatientCode(generateUniquePatientCode());
        patient.setFullName(user.getFullName());
        patient.setAge(request.getAge());
        patient.setGender(request.getGender());
        patient.setBloodGroup(request.getBloodGroup());
        patient.setPhone(request.getPhone());
        patient.setEmail(user.getEmail());
        patient.setAddress(request.getAddress());
        patientRepository.save(patient);

        return buildAuthResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse getCurrentUserProfile() {
        User user = getCurrentUser();
        return buildAuthResponse(user);
    }

    public User getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            throw new ApiException("Authentication required.", HttpStatus.UNAUTHORIZED);
        }
        return userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated user not found."));
    }

    public Patient getCurrentPatient() {
        User user = getCurrentUser();
        if (user.getRole() != Role.PATIENT) {
            throw new ForbiddenException("Only patient accounts have a personal patient profile.");
        }
        return patientRepository.findByUserId(user.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Patient profile not found for current user."));
    }

    public void verifyPatientMedicalAccess(Long patientId) {
        User user = getCurrentUser();
        if (user.getRole() == Role.DOCTOR) {
            return;
        }
        if (user.getRole() == Role.PATIENT) {
            Patient current = getCurrentPatient();
            if (!current.getId().equals(patientId)) {
                throw new ForbiddenException("Access denied: you can only access your own medical records.");
            }
            return;
        }
        throw new ForbiddenException("Receptionists are not authorized to access confidential medical reports or AI analyses.");
    }

    public String generateUniquePatientCode() {
        String code;
        do {
            code = "PAT-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        } while (patientRepository.existsByPatientCode(code));
        return code;
    }

    private AuthDtos.AuthResponse buildAuthResponse(User user) {
        AuthDtos.AuthResponse resp = new AuthDtos.AuthResponse();
        resp.setToken(jwtUtil.generateToken(user.getUsername(), user.getRole().name(), user.getId()));
        resp.setUserId(user.getId());
        resp.setUsername(user.getUsername());
        resp.setFullName(user.getFullName());
        resp.setEmail(user.getEmail());
        resp.setRole(user.getRole());
        if (user.getRole() == Role.PATIENT) {
            patientRepository.findByUserId(user.getId()).ifPresent(p -> {
                resp.setPatientId(p.getId());
                resp.setPatientCode(p.getPatientCode());
            });
        }
        return resp;
    }
}
