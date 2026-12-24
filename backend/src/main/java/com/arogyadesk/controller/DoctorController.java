package com.arogyadesk.controller;

import com.arogyadesk.dto.DashboardDtos;
import com.arogyadesk.dto.ReportDtos;
import com.arogyadesk.service.DashboardService;
import com.arogyadesk.service.MedicalReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/doctor")
@PreAuthorize("hasRole('DOCTOR')")
@Tag(name = "Doctor Dashboard & Reviews", description = "Dr. Alisha dashboard metrics and AI summary review workflow")
public class DoctorController {

    private final DashboardService dashboardService;
    private final MedicalReportService reportService;

    public DoctorController(DashboardService dashboardService, MedicalReportService reportService) {
        this.dashboardService = dashboardService;
        this.reportService = reportService;
    }

    @GetMapping("/dashboard")
    @Operation(summary = "Get Doctor dashboard statistics and recent clinic activity")
    public ResponseEntity<DashboardDtos.DoctorDashboardResponse> dashboard() {
        return ResponseEntity.ok(dashboardService.getDoctorDashboard());
    }

    @PostMapping("/analyses/{analysisId}/review")
    @Operation(summary = "Submit doctor review status and remarks for an AI analysis")
    public ResponseEntity<ReportDtos.AiAnalysisResponse> reviewAnalysis(
            @PathVariable Long analysisId,
            @Valid @RequestBody ReportDtos.DoctorReviewRequest request) {
        return ResponseEntity.ok(reportService.submitDoctorReview(analysisId, request));
    }
}
