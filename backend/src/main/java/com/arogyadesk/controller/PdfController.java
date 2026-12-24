package com.arogyadesk.controller;

import com.arogyadesk.dto.TrendDtos;
import com.arogyadesk.entity.GeneratedMedicalPdf;
import com.arogyadesk.service.PdfGenerationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pdfs")
@PreAuthorize("hasAnyRole('PATIENT', 'DOCTOR')")
@Tag(name = "Medical Summary PDFs", description = "Generate, view, and download Alisha Clinic preliminary medical PDFs")
public class PdfController {

    private final PdfGenerationService pdfService;

    public PdfController(PdfGenerationService pdfService) {
        this.pdfService = pdfService;
    }

    @PostMapping("/generate/{analysisId}")
    @Operation(summary = "Generate or refresh a downloadable medical summary PDF for an AI analysis")
    public ResponseEntity<TrendDtos.GeneratedPdfResponse> generate(@PathVariable Long analysisId) {
        return ResponseEntity.ok(pdfService.generateMedicalSummaryPdf(analysisId));
    }

    @GetMapping
    @Operation(summary = "List generated medical PDFs (patients see only own)")
    public ResponseEntity<List<TrendDtos.GeneratedPdfResponse>> list(@RequestParam(required = false) Long patientId) {
        if (patientId != null) {
            return ResponseEntity.ok(pdfService.getPdfsForPatient(patientId));
        }
        return ResponseEntity.ok(pdfService.getMyOrAllPdfs());
    }

    @GetMapping("/{pdfId}/download")
    @Operation(summary = "Download or view generated medical summary PDF")
    public ResponseEntity<byte[]> download(
            @PathVariable Long pdfId,
            @RequestParam(defaultValue = "attachment") String disposition) {
        GeneratedMedicalPdf pdf = pdfService.getPdfEntityAuthorized(pdfId);
        byte[] bytes = pdfService.downloadPdfBytes(pdfId);
        String disp = "inline".equalsIgnoreCase(disposition) ? "inline" : "attachment";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disp + "; filename=\"" + pdf.getFileName() + "\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(bytes);
    }
}
