package com.arogyadesk;

import com.arogyadesk.entity.MedicalReport;
import com.arogyadesk.entity.enums.ReportAnalysisStatus;
import com.arogyadesk.repository.AiAnalysisRepository;
import com.arogyadesk.repository.ChatMessageRepository;
import com.arogyadesk.repository.MedicalReportRepository;
import com.arogyadesk.service.GeminiService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lowagie.text.Document;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GeminiReliabilityIntegrationTests {

    private enum MockBehavior {
        PRIMARY_SUCCESS,
        PRIMARY_FAILS_FALLBACK_SUCCESS,
        BOTH_UNAVAILABLE,
        INVALID_API_KEY
    }

    private static HttpServer mockGeminiServer;
    private static final AtomicReference<MockBehavior> BEHAVIOR = new AtomicReference<>(MockBehavior.PRIMARY_SUCCESS);
    private static final AtomicInteger PRIMARY_CALLS = new AtomicInteger();
    private static final AtomicInteger FALLBACK_CALLS = new AtomicInteger();
    private static final AtomicInteger FALLBACK_VERIFY_CALLS = new AtomicInteger();
    private static final List<String> PATH_LOG = new CopyOnWriteArrayList<>();

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private MedicalReportRepository reportRepository;
    @Autowired private AiAnalysisRepository aiAnalysisRepository;
    @Autowired private ChatMessageRepository chatMessageRepository;

    @DynamicPropertySource
    static void registerGeminiMockProperties(DynamicPropertyRegistry registry) throws Exception {
        if (mockGeminiServer == null) {
            mockGeminiServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            mockGeminiServer.createContext("/v1beta/models", exchange -> {
                String method = exchange.getRequestMethod();
                String path = exchange.getRequestURI().getPath();
                byte[] bodyBytes = exchange.getRequestBody().readAllBytes();
                String reqBody = new String(bodyBytes, StandardCharsets.UTF_8);
                PATH_LOG.add(method + " " + path);

                int status = 200;
                String respJson;
                MockBehavior current = BEHAVIOR.get();

                if ("GET".equalsIgnoreCase(method) && path.endsWith("/gemini-3.5-flash-lite")) {
                    FALLBACK_VERIFY_CALLS.incrementAndGet();
                    respJson = """
                            {"name":"models/gemini-3.5-flash-lite","supportedGenerationMethods":["generateContent","countTokens"]}
                            """;
                } else if (path.contains("gemini-3.8-flash:generateContent")) {
                    PRIMARY_CALLS.incrementAndGet();
                    if (current == MockBehavior.PRIMARY_SUCCESS) {
                        respJson = buildGeminiOkPayload(reqBody);
                    } else if (current == MockBehavior.INVALID_API_KEY) {
                        status = 403;
                        respJson = "{\"error\":{\"code\":403,\"message\":\"PERMISSION_DENIED_RAW_DO_NOT_EXPOSE\",\"status\":\"PERMISSION_DENIED\"}}";
                    } else {
                        status = 503;
                        respJson = "{\"error\":{\"code\":503,\"message\":\"PRIMARY_UNAVAILABLE_RAW_DETAIL\"}}";
                    }
                } else if (path.contains("gemini-3.5-flash-lite:generateContent")) {
                    FALLBACK_CALLS.incrementAndGet();
                    if (current == MockBehavior.PRIMARY_FAILS_FALLBACK_SUCCESS) {
                        respJson = buildGeminiOkPayload(reqBody);
                    } else {
                        status = 429;
                        respJson = "{\"error\":{\"code\":429,\"message\":\"FALLBACK_RATE_LIMIT_RAW_DETAIL\"}}";
                    }
                } else {
                    status = 404;
                    respJson = "{\"error\":{\"code\":404,\"message\":\"Unknown endpoint\"}}";
                }

                byte[] out = respJson.getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(status, out.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(out);
                }
            });
            mockGeminiServer.start();
        }

        int port = mockGeminiServer.getAddress().getPort();
        registry.add("app.gemini.api-key", () -> "test-demo-key-123");
        registry.add("app.gemini.model", () -> "gemini-3.8-flash");
        registry.add("app.gemini.fallback-model", () -> "gemini-3.5-flash-lite");
        registry.add("app.gemini.retry-max-attempts", () -> "3");
        registry.add("app.gemini.retry-initial-delay-ms", () -> "15");
        registry.add("app.gemini.base-url", () -> "http://127.0.0.1:" + port + "/v1beta/models");
    }

    @AfterAll
    static void stopMockServer() {
        if (mockGeminiServer != null) {
            mockGeminiServer.stop(0);
            mockGeminiServer = null;
        }
    }

    @BeforeEach
    void resetCounters() {
        PRIMARY_CALLS.set(0);
        FALLBACK_CALLS.set(0);
        FALLBACK_VERIFY_CALLS.set(0);
        PATH_LOG.clear();
        BEHAVIOR.set(MockBehavior.PRIMARY_SUCCESS);
    }

    private static String buildGeminiOkPayload(String reqBody) {
        String innerText;
        if (reqBody.contains("UNTRUSTED_LAB_REPORT_DATA")) {
            innerText = """
                    {
                      "patientInfoSection": "PAT-1001 sample patient context",
                      "reportsAnalyzedSection": "CBC Lab Sheet",
                      "extractedTests": [
                        {
                          "reportId": 1,
                          "testName": "Hemoglobin",
                          "normalizedTestName": "Hemoglobin",
                          "measuredValue": "11.5",
                          "numericValue": 11.5,
                          "unit": "g/dL",
                          "referenceRange": "12.0 - 15.5 g/dL",
                          "refLow": 12.0,
                          "refHigh": 15.5,
                          "status": "LOW",
                          "testDate": "2026-11-25",
                          "notes": "Slightly below printed reference range"
                        }
                      ],
                      "normalFindingsSection": "WBC and Platelets are within printed ranges.",
                      "abnormalFindingsSection": "Hemoglobin is 11.5 g/dL (printed range: 12.0 - 15.5 g/dL).",
                      "simpleExplanationSection": "Hemoglobin helps carry oxygen throughout your body.",
                      "healthSuggestionsSection": "Discuss these results with Dr. Alisha during consultation.",
                      "doctorQuestionsSection": "Should I repeat a CBC test next month?",
                      "attentionLevel": "MODERATE - SCHEDULE DOCTOR REVIEW",
                      "disclaimerText": "Educational only."
                    }
                    """;
        } else {
            innerText = "Your uploaded CBC shows Hemoglobin at 11.5 g/dL. Please review this with Dr. Alisha.";
        }
        try {
            ObjectMapper mapper = new ObjectMapper();
            return mapper.writeValueAsString(
                    Map.of("candidates", List.of(
                            Map.of("content", Map.of("parts", List.of(Map.of("text", innerText))))
                    ))
            );
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String loginPatient01() throws Exception {
        String body = objectMapper.writeValueAsString(Map.of("username", "patient01", "password", "ArogyaP01_Xk9#2"));
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("token").asText();
    }

    private long uploadSamplePdfReport(String token, String filename) throws Exception {
        byte[] pdfBytes;
        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document doc = new Document();
            PdfWriter.getInstance(doc, baos);
            doc.open();
            doc.add(new Paragraph("ALISHA CLINIC LAB - COMPLETE BLOOD COUNT"));
            doc.add(new Paragraph("Hemoglobin: 11.5 g/dL (Reference Range: 12.0 - 15.5 g/dL)"));
            doc.add(new Paragraph("WBC Count: 6800 /cumm (Reference Range: 4000 - 11000 /cumm)"));
            doc.close();
            pdfBytes = baos.toByteArray();
        }
        MockMultipartFile file = new MockMultipartFile("files", filename, "application/pdf", pdfBytes);
        MvcResult res = mockMvc.perform(multipart("/api/reports/upload")
                        .file(file)
                        .param("reportCategory", "CBC / Complete Blood Count")
                        .param("reportDate", "2026-11-25")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get(0).get("id").asLong();
    }

    @Test
    void primarySuccess_endToEnd_reportAnalysisAndChatbot() throws Exception {
        String token = loginPatient01();
        long reportId = uploadSamplePdfReport(token, "primary_ok_cbc.pdf");

        BEHAVIOR.set(MockBehavior.PRIMARY_SUCCESS);

        mockMvc.perform(post("/api/reports/" + reportId + "/analyze")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.analysisCode").isNotEmpty())
                .andExpect(jsonPath("$.pdfId").isNotEmpty())
                .andExpect(jsonPath("$.disclaimerText").value(GeminiService.MANDATORY_DISCLAIMER));

        MedicalReport updated = reportRepository.findById(reportId).orElseThrow();
        assertEquals(ReportAnalysisStatus.ANALYZED, updated.getAnalysisStatus());
        assertEquals(1, PRIMARY_CALLS.get());
        assertEquals(0, FALLBACK_CALLS.get());

        // Separate chatbot check on primary
        mockMvc.perform(post("/api/chat")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("message", "Explain my Hemoglobin result"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sender").value("ASSISTANT"))
                .andExpect(jsonPath("$.messageText").value(containsString("Dr. Alisha")));

        assertEquals(2, PRIMARY_CALLS.get());
        assertEquals(0, FALLBACK_CALLS.get());
    }

    @Test
    void primaryFailure_thenVerifiedFallbackSuccess_forReportAndChatbot() throws Exception {
        String token = loginPatient01();
        long reportId = uploadSamplePdfReport(token, "fallback_ok_cbc.pdf");

        BEHAVIOR.set(MockBehavior.PRIMARY_FAILS_FALLBACK_SUCCESS);

        // Report analysis
        mockMvc.perform(post("/api/reports/" + reportId + "/analyze")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.disclaimerText").value(GeminiService.MANDATORY_DISCLAIMER));

        assertEquals(3, PRIMARY_CALLS.get(), "Primary model should be attempted 3 times before fallback");
        assertEquals(1, FALLBACK_VERIFY_CALLS.get(), "Fallback model must be verified via Gemini API before use");
        assertEquals(1, FALLBACK_CALLS.get(), "Fallback model should succeed on report analysis");
        assertEquals(ReportAnalysisStatus.ANALYZED, reportRepository.findById(reportId).orElseThrow().getAnalysisStatus());

        // Reset counters and test Chatbot separately
        PRIMARY_CALLS.set(0);
        FALLBACK_VERIFY_CALLS.set(0);
        FALLBACK_CALLS.set(0);

        mockMvc.perform(post("/api/chat")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("message", "Summarize my CBC"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sender").value("ASSISTANT"))
                .andExpect(jsonPath("$.messageText").value(containsString("11.5 g/dL")));

        assertEquals(3, PRIMARY_CALLS.get());
        assertEquals(1, FALLBACK_VERIFY_CALLS.get());
        assertEquals(1, FALLBACK_CALLS.get());
    }

    @Test
    void bothModelsUnavailable_marksPendingAiReview_andReturnsFriendlyMessageWithoutFakeData() throws Exception {
        String token = loginPatient01();
        long reportId = uploadSamplePdfReport(token, "outage_cbc.pdf");
        long initialAnalyses = aiAnalysisRepository.count();
        long initialChats = chatMessageRepository.count();

        BEHAVIOR.set(MockBehavior.BOTH_UNAVAILABLE);

        // 1. Report analysis outage -> 503 friendly error + NO fake AiAnalysis + PENDING_AI_REVIEW saved in DB
        mockMvc.perform(post("/api/reports/" + reportId + "/analyze")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(containsString("temporarily busy or unavailable")))
                .andExpect(jsonPath("$.message").value(not(containsString("PRIMARY_UNAVAILABLE_RAW_DETAIL"))))
                .andExpect(jsonPath("$.message").value(not(containsString("FALLBACK_RATE_LIMIT_RAW_DETAIL"))));

        assertEquals(initialAnalyses, aiAnalysisRepository.count(), "Must NEVER create fake AI analysis on outage");
        MedicalReport reportAfterFail = reportRepository.findById(reportId).orElseThrow();
        assertEquals(ReportAnalysisStatus.PENDING_AI_REVIEW, reportAfterFail.getAnalysisStatus());
        assertTrue(reportAfterFail.getOcrConfidenceNote().contains("Pending AI review"));
        assertEquals(3, PRIMARY_CALLS.get());
        assertEquals(1, FALLBACK_VERIFY_CALLS.get());
        assertEquals(3, FALLBACK_CALLS.get());

        // 2. Chatbot outage -> 503 friendly error + NO fake ChatMessage saved
        mockMvc.perform(post("/api/chat")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("message", "Can you explain?"))))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(containsString("temporarily busy or unavailable")))
                .andExpect(jsonPath("$.message").value(not(containsString("FALLBACK_RATE_LIMIT_RAW_DETAIL"))));

        assertEquals(initialChats, chatMessageRepository.count(), "Must NOT persist fake chat messages on outage");
    }

    @Test
    void invalidApiKey_doesNotRetry_doesNotExposeSecrets_marksPendingAiReview() throws Exception {
        String token = loginPatient01();
        long reportId = uploadSamplePdfReport(token, "invalid_key_cbc.pdf");
        long initialAnalyses = aiAnalysisRepository.count();

        BEHAVIOR.set(MockBehavior.INVALID_API_KEY);

        mockMvc.perform(post("/api/reports/" + reportId + "/analyze")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(containsString("AI service authentication failed")))
                .andExpect(jsonPath("$.message").value(not(containsString("PERMISSION_DENIED_RAW_DO_NOT_EXPOSE"))))
                .andExpect(jsonPath("$.message").value(not(containsString("test-demo-key-123"))));

        assertEquals(1, PRIMARY_CALLS.get(), "401/403 invalid key error must NOT retry");
        assertEquals(0, FALLBACK_CALLS.get(), "401/403 must NOT invoke fallback model");
        assertEquals(initialAnalyses, aiAnalysisRepository.count());
        assertEquals(ReportAnalysisStatus.PENDING_AI_REVIEW,
                reportRepository.findById(reportId).orElseThrow().getAnalysisStatus());

        // Chatbot invalid key check
        PRIMARY_CALLS.set(0);
        mockMvc.perform(post("/api/chat")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("message", "Hello?"))))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.message").value(containsString("AI service authentication failed")));
        assertEquals(1, PRIMARY_CALLS.get());
    }
}
