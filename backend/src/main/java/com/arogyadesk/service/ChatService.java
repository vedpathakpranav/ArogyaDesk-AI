package com.arogyadesk.service;

import com.arogyadesk.dto.ChatDtos;
import com.arogyadesk.entity.*;
import com.arogyadesk.entity.enums.ChatSender;
import com.arogyadesk.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ChatService {

    private final ChatMessageRepository chatMessageRepository;
    private final MedicalReportRepository reportRepository;
    private final ExtractedReportDataRepository extractedDataRepository;
    private final AiAnalysisRepository aiAnalysisRepository;
    private final HealthTrendRepository healthTrendRepository;
    private final GeminiService geminiService;
    private final AuthService authService;

    public ChatService(
            ChatMessageRepository chatMessageRepository,
            MedicalReportRepository reportRepository,
            ExtractedReportDataRepository extractedDataRepository,
            AiAnalysisRepository aiAnalysisRepository,
            HealthTrendRepository healthTrendRepository,
            GeminiService geminiService,
            AuthService authService) {
        this.chatMessageRepository = chatMessageRepository;
        this.reportRepository = reportRepository;
        this.extractedDataRepository = extractedDataRepository;
        this.aiAnalysisRepository = aiAnalysisRepository;
        this.healthTrendRepository = healthTrendRepository;
        this.geminiService = geminiService;
        this.authService = authService;
    }

    @Transactional
    public ChatDtos.ChatMessageResponse askAssistant(ChatDtos.ChatRequest request) {
        Patient patient = authService.getCurrentPatient();
        String sessionId = (request.getSessionId() != null && !request.getSessionId().isBlank())
                ? request.getSessionId().trim()
                : "default";
        String language = (request.getLanguage() != null && !request.getLanguage().isBlank())
                ? request.getLanguage().trim()
                : "English";

        List<ChatMessage> history = chatMessageRepository
                .findByPatientIdAndSessionIdOrderByCreatedAtAsc(patient.getId(), sessionId);

        List<MedicalReport> reports = reportRepository.findByPatientIdOrderByUploadedAtDesc(patient.getId());
        List<ExtractedReportData> tests = extractedDataRepository.findByPatientIdOrderByTestDateAscCreatedAtAsc(patient.getId());
        List<AiAnalysis> analyses = aiAnalysisRepository.findByPatientIdOrderByCreatedAtDesc(patient.getId());
        List<HealthTrend> trends = healthTrendRepository.findByPatientIdOrderByLatestDateDescIdDesc(patient.getId());

        // Ensure Gemini API is configured BEFORE saving or returning anything fake
        String replyText = geminiService.chatWithPatientContext(
                patient, reports, tests, analyses, trends, history, request.getMessage().trim(), language);

        ChatMessage userMsg = new ChatMessage();
        userMsg.setPatient(patient);
        userMsg.setSessionId(sessionId);
        userMsg.setSender(ChatSender.USER);
        userMsg.setLanguage(language);
        userMsg.setMessageText(request.getMessage().trim());
        chatMessageRepository.save(userMsg);

        ChatMessage botMsg = new ChatMessage();
        botMsg.setPatient(patient);
        botMsg.setSessionId(sessionId);
        botMsg.setSender(ChatSender.ASSISTANT);
        botMsg.setLanguage(language);
        botMsg.setMessageText(replyText);
        botMsg = chatMessageRepository.save(botMsg);

        return toResponse(botMsg);
    }

    @Transactional(readOnly = true)
    public List<ChatDtos.ChatMessageResponse> getHistory(String sessionId) {
        Patient patient = authService.getCurrentPatient();
        String sid = (sessionId != null && !sessionId.isBlank()) ? sessionId.trim() : "default";
        return chatMessageRepository.findByPatientIdAndSessionIdOrderByCreatedAtAsc(patient.getId(), sid)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public void clearHistory(String sessionId) {
        Patient patient = authService.getCurrentPatient();
        if (sessionId != null && !sessionId.isBlank()) {
            chatMessageRepository.deleteByPatientIdAndSessionId(patient.getId(), sessionId.trim());
        } else {
            chatMessageRepository.deleteByPatientId(patient.getId());
        }
    }

    private ChatDtos.ChatMessageResponse toResponse(ChatMessage m) {
        ChatDtos.ChatMessageResponse dto = new ChatDtos.ChatMessageResponse();
        dto.setId(m.getId());
        dto.setSessionId(m.getSessionId());
        dto.setSender(m.getSender());
        dto.setLanguage(m.getLanguage());
        dto.setMessageText(m.getMessageText());
        dto.setCreatedAt(m.getCreatedAt());
        return dto;
    }
}
