package com.arogyadesk.controller;

import com.arogyadesk.dto.ChatDtos;
import com.arogyadesk.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
@PreAuthorize("hasRole('PATIENT')")
@Tag(name = "Arogya AI Assistant", description = "Patient-only AI medical report chatbot (English & Marathi)")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    @Operation(summary = "Send a message to Arogya AI Assistant using authenticated patient's report context")
    public ResponseEntity<ChatDtos.ChatMessageResponse> send(@Valid @RequestBody ChatDtos.ChatRequest request) {
        return ResponseEntity.ok(chatService.askAssistant(request));
    }

    @GetMapping("/history")
    @Operation(summary = "Retrieve chat history for current patient")
    public ResponseEntity<List<ChatDtos.ChatMessageResponse>> history(
            @RequestParam(defaultValue = "default") String sessionId) {
        return ResponseEntity.ok(chatService.getHistory(sessionId));
    }

    @DeleteMapping("/history")
    @Operation(summary = "Clear chat history for current patient")
    public ResponseEntity<Map<String, String>> clear(
            @RequestParam(required = false) String sessionId) {
        chatService.clearHistory(sessionId);
        return ResponseEntity.ok(Map.of("message", "Conversation cleared."));
    }
}
