package com.medichannel.consultation.repository;

import com.medichannel.consultation.entity.ChatMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ChatMessageRepository extends JpaRepository<ChatMessage, UUID> {

    List<ChatMessage> findByConsultationIdOrderBySentAtAsc(UUID consultationId);
}
