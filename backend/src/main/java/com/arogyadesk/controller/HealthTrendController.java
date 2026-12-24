package com.arogyadesk.controller;

import com.arogyadesk.dto.TrendDtos;
import com.arogyadesk.entity.Patient;
import com.arogyadesk.entity.User;
import com.arogyadesk.entity.enums.Role;
import com.arogyadesk.exception.ForbiddenException;
import com.arogyadesk.service.AuthService;
import com.arogyadesk.service.HealthTrendService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/trends")
@PreAuthorize("hasAnyRole('PATIENT', 'DOCTOR')")
@Tag(name = "My Health Trends", description = "Compare comparable historical test values over time")
public class HealthTrendController {

    private final HealthTrendService healthTrendService;
    private final AuthService authService;

    public HealthTrendController(HealthTrendService healthTrendService, AuthService authService) {
        this.healthTrendService = healthTrendService;
        this.authService = authService;
    }

    @GetMapping
    @Operation(summary = "Get health trend comparisons for current patient or specified patient (Doctor)")
    public ResponseEntity<List<TrendDtos.HealthTrendResponse>> getTrends(@RequestParam(required = false) Long patientId) {
        User current = authService.getCurrentUser();
        Long targetId;
        if (current.getRole() == Role.PATIENT) {
            Patient own = authService.getCurrentPatient();
            targetId = own.getId();
        } else if (current.getRole() == Role.DOCTOR) {
            if (patientId == null) {
                throw new com.arogyadesk.exception.ApiException("patientId is required for Doctor view.", org.springframework.http.HttpStatus.BAD_REQUEST);
            }
            targetId = patientId;
        } else {
            throw new ForbiddenException("Receptionists cannot access patient health trends.");
        }
        return ResponseEntity.ok(healthTrendService.getTrendsForPatient(targetId));
    }
}
