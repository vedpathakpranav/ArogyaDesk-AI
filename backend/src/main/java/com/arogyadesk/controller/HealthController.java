package com.arogyadesk.controller;

import com.arogyadesk.service.GeminiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/health")
@Tag(name = "System Health", description = "Service health and AI configuration status")
public class HealthController {

    private final GeminiService geminiService;

    public HealthController(GeminiService geminiService) {
        this.geminiService = geminiService;
    }

    @GetMapping
    @Operation(summary = "Check API health and Gemini AI configuration status")
    public Map<String, Object> health() {
        return Map.of(
                "status", "UP",
                "application", "ArogyDesk AI - Alisha Clinic",
                "geminiConfigured", geminiService.isConfigured()
        );
    }
}
