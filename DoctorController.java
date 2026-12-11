package com.medichannel.doctor.controller;

import com.medichannel.doctor.service.DoctorWorkflowService;
import com.medichannel.doctor.service.DoctorWorkflowService.DoctorPatientEntryDto;
import com.medichannel.doctor.service.DoctorWorkflowService.DoctorSessionDto;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/doctor")
@PreAuthorize("hasRole('DOCTOR')")
public class DoctorController {

    private final DoctorWorkflowService doctorWorkflowService;

    public DoctorController(DoctorWorkflowService doctorWorkflowService) {
        this.doctorWorkflowService = doctorWorkflowService;
    }

    @GetMapping("/sessions")
    public ResponseEntity<List<DoctorSessionDto>> getSessions(@AuthenticationPrincipal UUID userId) {
        return ResponseEntity.ok(doctorWorkflowService.getOwnSessions(userId));
    }

    @GetMapping("/sessions/{sessionId}/patients")
    public ResponseEntity<List<DoctorPatientEntryDto>> getPatients(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID sessionId) {
        return ResponseEntity.ok(doctorWorkflowService.getSessionPatients(userId, sessionId));
    }

    @PostMapping("/sessions/{sessionId}/start")
    public ResponseEntity<DoctorSessionDto> startSession(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID sessionId) {
        return ResponseEntity.ok(doctorWorkflowService.startSession(userId, sessionId));
    }

    @PostMapping("/sessions/{sessionId}/call-next")
    public ResponseEntity<DoctorPatientEntryDto> callNext(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID sessionId) {
        return ResponseEntity.ok(doctorWorkflowService.callNextPatient(userId, sessionId));
    }

    @PostMapping("/sessions/{sessionId}/end")
    public ResponseEntity<DoctorSessionDto> endSession(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID sessionId) {
        return ResponseEntity.ok(doctorWorkflowService.endSession(userId, sessionId));
    }

    @PostMapping("/appointments/{appointmentId}/complete")
    public ResponseEntity<Void> completeAppointment(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID appointmentId) {
        doctorWorkflowService.markAppointmentCompleted(userId, appointmentId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/appointments/{appointmentId}/no-show")
    public ResponseEntity<Void> noShowAppointment(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID appointmentId) {
        doctorWorkflowService.markAppointmentNoShow(userId, appointmentId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/appointments/{appointmentId}/consultation")
    public ResponseEntity<Map<String, UUID>> openConsultation(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID appointmentId,
            HttpServletRequest request) {
        UUID consultationId = doctorWorkflowService.openOrStartConsultation(
                userId, appointmentId, request.getRemoteAddr()
        );
        return ResponseEntity.ok(Map.of("consultationId", consultationId));
    }

    @PutMapping("/consultations/{consultationId}")
    public ResponseEntity<Void> updateNotes(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID consultationId,
            @Valid @RequestBody ConsultationNotesRequest request) {
        doctorWorkflowService.updateConsultationNotes(
                userId,
                consultationId,
                request.diagnosisSummary(),
                request.advice(),
                request.prescription()
        );
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/consultations/{consultationId}/end")
    public ResponseEntity<Void> endConsultation(
            @AuthenticationPrincipal UUID userId,
            @PathVariable UUID consultationId) {
        doctorWorkflowService.endConsultation(userId, consultationId);
        return ResponseEntity.noContent().build();
    }

    public record ConsultationNotesRequest(
            @Size(max = 5000) String diagnosisSummary,
            @Size(max = 5000) String advice,
            @Size(max = 5000) String prescription
    ) {
    }
}
