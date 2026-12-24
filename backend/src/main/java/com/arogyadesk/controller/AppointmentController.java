package com.arogyadesk.controller;

import com.arogyadesk.dto.AppointmentDtos;
import com.arogyadesk.service.AppointmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/appointments")
@Tag(name = "Appointments", description = "Book, update, list, and manage clinic appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    @Operation(summary = "Book a new appointment with conflict validation")
    public ResponseEntity<AppointmentDtos.AppointmentResponse> create(@Valid @RequestBody AppointmentDtos.AppointmentRequest request) {
        return ResponseEntity.ok(appointmentService.createAppointment(request));
    }

    @GetMapping
    @Operation(summary = "Get appointments (filtered optionally by date for staff; patients see only own)")
    public ResponseEntity<List<AppointmentDtos.AppointmentResponse>> list(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(appointmentService.getAppointments(date));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update appointment date, time, or reason")
    public ResponseEntity<AppointmentDtos.AppointmentResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody AppointmentDtos.AppointmentRequest request) {
        return ResponseEntity.ok(appointmentService.updateAppointment(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('DOCTOR', 'RECEPTIONIST', 'PATIENT')")
    @Operation(summary = "Update appointment status (Confirm, Complete, Cancel)")
    public ResponseEntity<AppointmentDtos.AppointmentResponse> updateStatus(
            @PathVariable Long id,
            @Valid @RequestBody AppointmentDtos.AppointmentStatusRequest request) {
        return ResponseEntity.ok(appointmentService.updateStatus(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Cancel an appointment")
    public ResponseEntity<AppointmentDtos.AppointmentResponse> cancel(@PathVariable Long id) {
        return ResponseEntity.ok(appointmentService.cancelAppointment(id));
    }
}
