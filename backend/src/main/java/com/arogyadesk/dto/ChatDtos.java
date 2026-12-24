package com.arogyadesk.dto;

import com.arogyadesk.entity.enums.ChatSender;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

public class ChatDtos {

    public static class ChatRequest {
        @NotBlank(message = "Message is required")
        private String message;
        private String language = "English";
        private String sessionId = "default";

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getLanguage() { return language; }
        public void setLanguage(String language) { this.language = language; }
        public String getSessionId() { return sessionId; }
        public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    }

    public static class ChatMessageResponse {
        private Long id;
        private String sessionId;
        private ChatSender sender;
        private String language;
        private String messageText;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getSessionId() { return sessionId; }
        public void setSessionId(String sessionId) { this.sessionId = sessionId; }
        public ChatSender getSender() { return sender; }
        public void setSender(ChatSender sender) { this.sender = sender; }
        public String getLanguage() { return language; }
        public void setLanguage(String language) { this.language = language; }
        public String getMessageText() { return messageText; }
        public void setMessageText(String messageText) { this.messageText = messageText; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}
