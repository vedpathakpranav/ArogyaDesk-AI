package com.arogyadesk.service;

import com.arogyadesk.entity.MedicalReport;
import com.arogyadesk.entity.Patient;
import com.arogyadesk.entity.User;
import com.arogyadesk.exception.ApiException;
import com.arogyadesk.exception.ConfigurationMissingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class GeminiServiceTest {

    private ObjectMapper objectMapper;
    private List<String> requestLog;
    private List<Long> sleepDelays;
    private Patient samplePatient;
    private List<MedicalReport> sampleReports;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        requestLog = new ArrayList<>();
        sleepDelays = new ArrayList<>();

        User u = new User();
        u.setId(1L);
        u.setUsername("patient01");

        samplePatient = new Patient();
        samplePatient.setId(1L);
        samplePatient.setPatientCode("PAT-1001");
        samplePatient.setAge(30);
        samplePatient.setGender("Female");
        samplePatient.setBloodGroup("O+");
        samplePatient.setUser(u);

        MedicalReport r = new MedicalReport();
        r.setId(10L);
        r.setPatient(samplePatient);
        r.setOriginalFilename("cbc_sample.pdf");
        r.setReportCategory("CBC / Complete Blood Count");
        r.setReportDate(LocalDate.of(2026, 11, 20));
        r.setExtractionMethod("PDFBOX_TEXT");
        r.setExtractedText("Hemoglobin: 11.4 g/dL (Reference Range: 12.0 - 15.5 g/dL)");
        r.setUploadedAt(LocalDateTime.now());
        sampleReports = List.of(r);
    }

    private String geminiSuccessPayload(String innerText) {
        try {
            return objectMapper.writeValueAsString(
                    java.util.Map.of("candidates", List.of(
                            java.util.Map.of("content",
                                    java.util.Map.of("parts", List.of(
                                            java.util.Map.of("text", innerText)
                                    ))
                            )
                    ))
            );
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String sampleAnalysisJson() {
        return """
                {
                  "patientInfoSection": "PAT-1001, 30 yrs, Female",
                  "reportsAnalyzedSection": "CBC Report dated 2026-11-20",
                  "extractedTests": [
                    {
                      "reportId": 10,
                      "testName": "Hemoglobin",
                      "normalizedTestName": "Hemoglobin",
                      "measuredValue": "11.4",
                      "numericValue": 11.4,
                      "unit": "g/dL",
                      "referenceRange": "12.0 - 15.5 g/dL",
                      "refLow": 12.0,
                      "refHigh": 15.5,
                      "status": "LOW",
                      "testDate": "2026-11-20",
                      "notes": "Slightly below printed laboratory range"
                    }
                  ],
                  "normalFindingsSection": "No other abnormal findings noted in extracted sample.",
                  "abnormalFindingsSection": "Hemoglobin is 11.4 g/dL, slightly below 12.0 - 15.5 g/dL.",
                  "simpleExplanationSection": "Hemoglobin carries oxygen in red blood cells.",
                  "healthSuggestionsSection": "Share this report with Dr. Alisha for clinical correlation.",
                  "doctorQuestionsSection": "Should I repeat a CBC in 8 weeks?",
                  "attentionLevel": "MODERATE - SCHEDULE DOCTOR REVIEW",
                  "disclaimerText": "AI-generated preliminary medical information for educational purposes only. This is not a medical diagnosis or a replacement for consultation with a qualified healthcare professional."
                }
                """;
    }

    @Test
    void primaryModelSuccess_reportAnalysisAndChat_noRetryOrFallback() {
        GeminiService service = new GeminiService(
                objectMapper,
                (method, url, body) -> {
                    requestLog.add(method + " " + url);
                    if (body.contains("UNTRUSTED_LAB_REPORT_DATA")) {
                        return new GeminiService.HttpResult(200, geminiSuccessPayload(sampleAnalysisJson()));
                    }
                    return new GeminiService.HttpResult(200, geminiSuccessPayload("Your hemoglobin of 11.4 g/dL is slightly below the printed range. Please consult Dr. Alisha."));
                },
                sleepDelays::add
        );
        service.configureForTest(
                "secret-test-key",
                "gemini-3.8-flash",
                "gemini-3.5-flash-lite",
                3,
                1000L,
                "https://mock.gemini/v1beta/models"
        );

        JsonNode analysis = service.analyzeMedicalReports(samplePatient, sampleReports, false);
        assertEquals("LOW", analysis.path("extractedTests").get(0).path("status").asText());
        assertEquals(GeminiService.MANDATORY_DISCLAIMER, analysis.path("disclaimerText").asText());

        String chatReply = service.chatWithPatientContext(
                samplePatient, sampleReports, List.of(), List.of(), List.of(), List.of(),
                "What does my hemoglobin mean?", "English"
        );
        assertTrue(chatReply.contains("Dr. Alisha"));

        assertEquals(2, requestLog.size());
        assertTrue(requestLog.stream().allMatch(req -> req.contains("/gemini-3.8-flash:generateContent")));
        assertTrue(sleepDelays.isEmpty(), "Primary success must not trigger backoff sleeps");
    }

    @Test
    void retryOn503And429WithExponentialBackoff_thenPrimarySucceeds() {
        Queue<GeminiService.HttpResult> responses = new ArrayDeque<>(List.of(
                new GeminiService.HttpResult(503, "{\"error\":{\"message\":\"Service overloaded RAW\"}}"),
                new GeminiService.HttpResult(429, "{\"error\":{\"message\":\"Rate limit exceeded RAW\"}}"),
                new GeminiService.HttpResult(200, geminiSuccessPayload("Recovered on third attempt."))
        ));

        GeminiService service = new GeminiService(
                objectMapper,
                (method, url, body) -> {
                    requestLog.add(method + " " + url);
                    return responses.remove();
                },
                sleepDelays::add
        );
        service.configureForTest(
                "secret-test-key",
                "gemini-3.8-flash",
                "gemini-3.5-flash-lite",
                3,
                1000L,
                "https://mock.gemini/v1beta/models"
        );

        String reply = service.chatWithPatientContext(
                samplePatient, sampleReports, List.of(), List.of(), List.of(), List.of(),
                "Explain my CBC", "English"
        );

        assertEquals("Recovered on third attempt.", reply);
        assertEquals(3, requestLog.size());
        assertTrue(requestLog.stream().allMatch(req -> req.contains("/gemini-3.8-flash:generateContent")));
        assertEquals(List.of(1000L, 2000L), sleepDelays, "Exponential backoff must double delay between retries");
    }

    @Test
    void nonRetryableClientErrors_400_401_403_404_doNotRetryAndHideRawErrors() {
        int[] statuses = {401, 403, 404, 400};
        String[] bodies = {
                "{\"error\":{\"message\":\"Unauthorized key secret-test-key\"}}",
                "{\"error\":{\"message\":\"Forbidden key secret-test-key\"}}",
                "{\"error\":{\"message\":\"Model not found RAW_STACK\"}}",
                "{\"error\":{\"status\":\"INVALID_ARGUMENT\",\"message\":\"API_KEY_INVALID for secret-test-key\"}}"
        };

        for (int i = 0; i < statuses.length; i++) {
            requestLog.clear();
            sleepDelays.clear();
            int code = statuses[i];
            String body = bodies[i];

            GeminiService service = new GeminiService(
                    objectMapper,
                    (method, url, reqBody) -> {
                        requestLog.add(method + " " + url);
                        return new GeminiService.HttpResult(code, body);
                    },
                    sleepDelays::add
            );
            service.configureForTest(
                    "secret-test-key",
                    "gemini-3.8-flash",
                    "gemini-3.5-flash-lite",
                    3,
                    1000L,
                    "https://mock.gemini/v1beta/models"
            );

            ApiException thrown = assertThrows(ApiException.class, () ->
                    service.chatWithPatientContext(
                            samplePatient, sampleReports, List.of(), List.of(), List.of(), List.of(),
                            "Hello", "English"
                    ));

            assertEquals(1, requestLog.size(), "HTTP " + code + " must not be retried or fall back");
            assertTrue(sleepDelays.isEmpty(), "HTTP " + code + " must not sleep");
            assertFalse(thrown.getMessage().contains("secret-test-key"), "API key must never leak");
            assertFalse(thrown.getMessage().contains("RAW_STACK"), "Raw backend payload must never leak");
            if (code == 401 || code == 403 || code == 400) {
                assertInstanceOf(ConfigurationMissingException.class, thrown);
                assertTrue(thrown.getMessage().contains("GEMINI_API_KEY"));
            } else {
                assertEquals(HttpStatus.SERVICE_UNAVAILABLE, thrown.getStatus());
            }
        }
    }

    @Test
    void primaryFailsAfterRetries_verifiesFallbackAndSucceeds_forReportAndChat() {
        AtomicReference<String> mode = new AtomicReference<>("REPORT");
        GeminiService service = new GeminiService(
                objectMapper,
                (method, url, body) -> {
                    requestLog.add(method + " " + url);
                    if ("GET".equals(method) && url.contains("/gemini-3.5-flash-lite?")) {
                        return new GeminiService.HttpResult(200, """
                                {"name":"models/gemini-3.5-flash-lite","supportedGenerationMethods":["generateContent","countTokens"]}
                                """);
                    }
                    if (url.contains("/gemini-3.8-flash:generateContent")) {
                        return new GeminiService.HttpResult(503, "{\"error\":{\"message\":\"Primary overloaded\"}}");
                    }
                    if (url.contains("/gemini-3.5-flash-lite:generateContent")) {
                        if ("REPORT".equals(mode.get())) {
                            return new GeminiService.HttpResult(200, geminiSuccessPayload(sampleAnalysisJson()));
                        }
                        return new GeminiService.HttpResult(200, geminiSuccessPayload("Fallback chat response for PAT-1001."));
                    }
                    return new GeminiService.HttpResult(500, "Unexpected request");
                },
                sleepDelays::add
        );
        service.configureForTest(
                "secret-test-key",
                "gemini-3.8-flash",
                "gemini-3.5-flash-lite",
                3,
                100L,
                "https://mock.gemini/v1beta/models"
        );

        // 1. Report analysis falls back cleanly after 3 primary retries + model verification GET
        JsonNode analysis = service.analyzeMedicalReports(samplePatient, sampleReports, false);
        assertEquals("Hemoglobin", analysis.path("extractedTests").get(0).path("testName").asText());
        assertEquals(5, requestLog.size());
        assertEquals("GET https://mock.gemini/v1beta/models/gemini-3.5-flash-lite?key=secret-test-key", requestLog.get(3));
        assertTrue(requestLog.get(4).startsWith("POST https://mock.gemini/v1beta/models/gemini-3.5-flash-lite:generateContent"));
        assertEquals(List.of(100L, 200L), sleepDelays);

        // 2. Chatbot also verifies and uses fallback cleanly
        requestLog.clear();
        sleepDelays.clear();
        mode.set("CHAT");
        String reply = service.chatWithPatientContext(
                samplePatient, sampleReports, List.of(), List.of(), List.of(), List.of(),
                "Summarize my report", "English"
        );
        assertEquals("Fallback chat response for PAT-1001.", reply);
        assertEquals(5, requestLog.size());
        assertTrue(requestLog.get(4).contains("/gemini-3.5-flash-lite:generateContent"));
    }

    @Test
    void configuredFallback404_discoversActiveFlashModelFromModelsList() {
        GeminiService service = new GeminiService(
                objectMapper,
                (method, url, body) -> {
                    requestLog.add(method + " " + url);
                    if (url.contains("/gemini-3.8-flash:generateContent")) {
                        return new GeminiService.HttpResult(429, "{\"error\":\"rate limit\"}");
                    }
                    if ("GET".equals(method) && url.contains("/gemini-3.5-flash-lite?")) {
                        return new GeminiService.HttpResult(404, "{\"error\":\"not found\"}");
                    }
                    if ("GET".equals(method) && url.endsWith("/models?key=secret-test-key")) {
                        return new GeminiService.HttpResult(200, """
                                {
                                  "models": [
                                    {"name":"models/embedding-001","supportedGenerationMethods":["embedContent"]},
                                    {"name":"models/gemini-3.6-flash","supportedGenerationMethods":["generateContent"]}
                                  ]
                                }
                                """);
                    }
                    if (url.contains("/gemini-3.6-flash:generateContent")) {
                        return new GeminiService.HttpResult(200, geminiSuccessPayload("Answered via discovered gemini-3.6-flash"));
                    }
                    return new GeminiService.HttpResult(500, "Unexpected");
                },
                sleepDelays::add
        );
        service.configureForTest(
                "secret-test-key",
                "gemini-3.8-flash",
                "gemini-3.5-flash-lite",
                3,
                50L,
                "https://mock.gemini/v1beta/models"
        );

        String reply = service.chatWithPatientContext(
                samplePatient, sampleReports, List.of(), List.of(), List.of(), List.of(),
                "Check status", "English"
        );
        assertEquals("Answered via discovered gemini-3.6-flash", reply);
        assertTrue(requestLog.stream().anyMatch(r -> r.contains("/gemini-3.6-flash:generateContent")));
    }

    @Test
    void bothModelsUnavailable_andIoFailure_throwFriendlyError() {
        GeminiService service = new GeminiService(
                objectMapper,
                (method, url, body) -> {
                    requestLog.add(method + " " + url);
                    if ("GET".equals(method)) {
                        return new GeminiService.HttpResult(200, """
                                {"name":"models/gemini-3.5-flash-lite","supportedGenerationMethods":["generateContent"]}
                                """);
                    }
                    if (url.contains("gemini-3.8-flash")) {
                        throw new IOException("Simulated socket timeout");
                    }
                    return new GeminiService.HttpResult(503, "{\"error\":{\"message\":\"SENSITIVE_RAW_503_TRACE\"}}");
                },
                sleepDelays::add
        );
        service.configureForTest(
                "secret-test-key",
                "gemini-3.8-flash",
                "gemini-3.5-flash-lite",
                3,
                25L,
                "https://mock.gemini/v1beta/models"
        );

        ApiException ex = assertThrows(ApiException.class, () ->
                service.analyzeMedicalReports(samplePatient, sampleReports, false));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, ex.getStatus());
        assertFalse(ex.getMessage().contains("SENSITIVE_RAW_503_TRACE"));
        assertFalse(ex.getMessage().contains("socket timeout"));
        assertTrue(ex.getMessage().contains("temporarily busy or unavailable"));
        assertEquals(List.of(25L, 50L, 25L, 50L), sleepDelays);
    }
}
