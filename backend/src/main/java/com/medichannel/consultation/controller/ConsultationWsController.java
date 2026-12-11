package com.medichannel.consultation.controller;

import com.medichannel.consultation.service.ConsultationService;
import com.medichannel.user.entity.Role;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.util.UUID;

@Controller
public class ConsultationWsController {

    private final ConsultationService consultationService;

    public ConsultationWsController(ConsultationService consultationService) {
        this.consultationService = consultationService;
    }

    @MessageMapping("/consultations/{consultationId}/chat")
    public void handleChatMessage(
            @DestinationVariable UUID consultationId,
            @Payload ChatPayload payload,
            Principal principal) {

        Authentication auth = (Authentication) principal;
        UUID userId = UUID.fromString(auth.getName());
        String authority = auth.getAuthorities().iterator().next().getAuthority();
        Role role = Role.fromString(authority.startsWith("ROLE_") ? authority.substring(5) : authority);

        consultationService.sendChatMessage(userId, role, consultationId, payload != null ? payload.message() : null);
    }

    public record ChatPayload(String message) {
    }
}
