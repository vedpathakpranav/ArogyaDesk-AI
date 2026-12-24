package com.arogyadesk.repository;

import com.arogyadesk.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ChatMessageRepository extends JpaRepository<ChatMessage, Long> {
    List<ChatMessage> findByPatientIdAndSessionIdOrderByCreatedAtAsc(Long patientId, String sessionId);
    List<ChatMessage> findByPatientIdOrderByCreatedAtAsc(Long patientId);
    void deleteByPatientIdAndSessionId(Long patientId, String sessionId);
    void deleteByPatientId(Long patientId);
}
