package com.arogyadesk.controller;

import com.arogyadesk.dto.PatientDtos;
import com.arogyadesk.service.PatientService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
@Tag(name = "Patients", description = "Patient registration, profile management, and search")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('DOCTOR', 'RECEPTIONIST')")
    @Operation(summary = "Register a new patient (Doctor or Receptionist)")
    public ResponseEntity<PatientDtos.PatientResponse> registerPatient(@Valid @RequestBody PatientDtos.PatientRequest request) {
        return ResponseEntity.ok(patientService.registerPatientByStaff(request));
    }

    @GetMapping
    @Operation(summary = "List or search patients (patients see only their own profile)")
    public ResponseEntity<List<PatientDtos.PatientResponse>> listPatients(@RequestParam(required = false) String q) {
        return ResponseEntity.ok(patientService.getAllPatients(q));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get patient profile by ID")
    public ResponseEntity<PatientDtos.PatientResponse> getPatient(@PathVariable Long id) {
        return ResponseEntity.ok(patientService.getPatientById(id));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update patient profile")
    public ResponseEntity<PatientDtos.PatientResponse> updatePatient(
            @PathVariable Long id,
            @Valid @RequestBody PatientDtos.PatientRequest request) {
        return ResponseEntity.ok(patientService.updatePatient(id, request));
    }
}
