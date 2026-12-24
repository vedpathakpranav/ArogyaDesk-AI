package com.arogyadesk.controller;

import com.arogyadesk.dto.ReportDtos;
import com.arogyadesk.entity.MedicalReport;
import com.arogyadesk.service.MedicalReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
@PreAuthorize("hasAnyRole('PATIENT', 'DOCTOR')")
@Tag(name = "Medical Reports & AI Analysis", description = "Upload reports, extract text via PDFBox/Tesseract OCR, and run Gemini AI analysis")
public class MedicalReportController {

    private final MedicalReportService reportService;

    public MedicalReportController(MedicalReportService reportService) {
        this.reportService = reportService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload one or multiple medical reports (PDF, JPG, JPEG, PNG) and extract text")
    public ResponseEntity<List<ReportDtos.MedicalReportResponse>> upload(
            @RequestPart("files") List<MultipartFile> files,
            @RequestParam(required = false) Long patientId,
            @RequestParam(required = false) String reportCategory,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate reportDate) {
        return ResponseEntity.ok(reportService.uploadReports(files, patientId, reportCategory, reportDate));
    }

    @GetMapping
    @Operation(summary = "List uploaded reports (patients see only own; doctor can filter by patientId)")
    public ResponseEntity<List<ReportDtos.MedicalReportResponse>> list(@RequestParam(required = false) Long patientId) {
        return ResponseEntity.ok(reportService.getReports(patientId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get medical report details and extracted test values")
    public ResponseEntity<ReportDtos.MedicalReportResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(reportService.getReportDetails(id));
    }

    @GetMapping("/{id}/file")
    @Operation(summary = "Download original uploaded medical report file securely")
    public ResponseEntity<byte[]> downloadOriginal(@PathVariable Long id) {
        MedicalReport report = reportService.getAuthorizedReportEntity(id);
        byte[] bytes = reportService.downloadOriginalReport(id);
        MediaType mediaType = "PDF".equalsIgnoreCase(report.getFileType())
                ? MediaType.APPLICATION_PDF
                : ("PNG".equalsIgnoreCase(report.getFileType()) ? MediaType.IMAGE_PNG : MediaType.IMAGE_JPEG);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + report.getOriginalFilename() + "\"")
                .contentType(mediaType)
                .body(bytes);
    }

    @PostMapping("/{id}/extract")
    @Operation(summary = "Re-run PDFBox / Tesseract OCR text extraction for a report")
    public ResponseEntity<ReportDtos.MedicalReportResponse> extract(@PathVariable Long id) {
        return ResponseEntity.ok(reportService.extractTextForReport(id));
    }

    @PostMapping("/{id}/analyze")
    @Operation(summary = "Run AI medical analysis for a single report")
    public ResponseEntity<ReportDtos.AiAnalysisResponse> analyzeSingle(@PathVariable Long id) {
        return ResponseEntity.ok(reportService.analyzeReports(List.of(id)));
    }

    @PostMapping("/analyze-multiple")
    @Operation(summary = "Run AI analysis for one or consolidated analysis for multiple reports")
    public ResponseEntity<ReportDtos.AiAnalysisResponse> analyzeMultiple(@Valid @RequestBody ReportDtos.AnalyzeReportsRequest request) {
        return ResponseEntity.ok(reportService.analyzeReports(request.getReportIds()));
    }

    @GetMapping("/analyses")
    @Operation(summary = "List AI medical analyses (patients see only own)")
    public ResponseEntity<List<ReportDtos.AiAnalysisResponse>> listAnalyses(@RequestParam(required = false) Long patientId) {
        return ResponseEntity.ok(reportService.getAnalyses(patientId));
    }

    @GetMapping("/analyses/{analysisId}")
    @Operation(summary = "Get a single AI medical analysis summary")
    public ResponseEntity<ReportDtos.AiAnalysisResponse> getAnalysis(@PathVariable Long analysisId) {
        return ResponseEntity.ok(reportService.getAnalysisById(analysisId));
    }
}
