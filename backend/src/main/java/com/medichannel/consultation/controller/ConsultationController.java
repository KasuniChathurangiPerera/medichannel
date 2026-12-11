package com.medichannel.consultation.controller;

import com.medichannel.consultation.service.ConsultationService;
import com.medichannel.consultation.service.ConsultationService.ChatMessageDto;
import com.medichannel.consultation.service.ConsultationService.ConsultationDetailResponse;
import com.medichannel.user.entity.Role;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping("/api/consultations")
@PreAuthorize("hasAnyRole('CUSTOMER', 'DOCTOR')")
public class ConsultationController {

    private final ConsultationService consultationService;

    public ConsultationController(ConsultationService consultationService) {
        this.consultationService = consultationService;
    }

    @GetMapping("/{consultationId}")
    public ResponseEntity<ConsultationDetailResponse> getConsultation(
            @AuthenticationPrincipal UUID userId,
            Authentication authentication,
            @PathVariable UUID consultationId,
            HttpServletRequest request) {

        Role role = extractRole(authentication);
        return ResponseEntity.ok(
                consultationService.getConsultation(userId, role, consultationId, request.getRemoteAddr())
        );
    }

    @GetMapping("/by-appointment/{appointmentId}")
    public ResponseEntity<ConsultationDetailResponse> getByAppointment(
            @AuthenticationPrincipal UUID userId,
            Authentication authentication,
            @PathVariable UUID appointmentId,
            HttpServletRequest request) {

        Role role = extractRole(authentication);
        return ResponseEntity.ok(
                consultationService.getConsultationByAppointment(userId, role, appointmentId, request.getRemoteAddr())
        );
    }

    @PostMapping("/{consultationId}/messages")
    public ResponseEntity<ChatMessageDto> sendMessage(
            @AuthenticationPrincipal UUID userId,
            Authentication authentication,
            @PathVariable UUID consultationId,
            @Valid @RequestBody SendChatRequest request) {

        Role role = extractRole(authentication);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(consultationService.sendChatMessage(userId, role, consultationId, request.message()));
    }

    private Role extractRole(Authentication authentication) {
        String authority = authentication.getAuthorities().iterator().next().getAuthority();
        return Role.fromString(authority.startsWith("ROLE_") ? authority.substring(5) : authority);
    }

    public record SendChatRequest(
            @NotBlank @Size(max = 1000) String message
    ) {
    }
}
