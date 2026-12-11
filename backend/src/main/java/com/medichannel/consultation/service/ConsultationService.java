package com.medichannel.consultation.service;

import com.medichannel.appointment.entity.Appointment;
import com.medichannel.appointment.repository.AppointmentRepository;
import com.medichannel.audit.service.AuditLogService;
import com.medichannel.consultation.entity.ChatMessage;
import com.medichannel.consultation.entity.Consultation;
import com.medichannel.consultation.repository.ChatMessageRepository;
import com.medichannel.consultation.repository.ConsultationRepository;
import com.medichannel.doctor.entity.Doctor;
import com.medichannel.doctor.repository.DoctorRepository;
import com.medichannel.patient.entity.Patient;
import com.medichannel.patient.repository.PatientRepository;
import com.medichannel.security.ConsultationAccessService;
import com.medichannel.security.EncryptionService;
import com.medichannel.session.entity.Session;
import com.medichannel.session.repository.SessionRepository;
import com.medichannel.user.entity.Role;
import com.medichannel.user.entity.UserAccount;
import com.medichannel.user.repository.UserAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Service
@SuppressWarnings("null")
public class ConsultationService {

    private final ConsultationRepository consultationRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final AppointmentRepository appointmentRepository;
    private final SessionRepository sessionRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final UserAccountRepository userRepository;
    private final ConsultationAccessService consultationAccessService;
    private final EncryptionService encryptionService;
    private final AuditLogService auditLogService;
    private final SimpMessagingTemplate messagingTemplate;

    public ConsultationService(
            ConsultationRepository consultationRepository,
            ChatMessageRepository chatMessageRepository,
            AppointmentRepository appointmentRepository,
            SessionRepository sessionRepository,
            DoctorRepository doctorRepository,
            PatientRepository patientRepository,
            UserAccountRepository userRepository,
            ConsultationAccessService consultationAccessService,
            EncryptionService encryptionService,
            AuditLogService auditLogService,
            SimpMessagingTemplate messagingTemplate) {
        this.consultationRepository = consultationRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.appointmentRepository = appointmentRepository;
        this.sessionRepository = sessionRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.consultationAccessService = consultationAccessService;
        this.encryptionService = encryptionService;
        this.auditLogService = auditLogService;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional(readOnly = true)
    public ConsultationDetailResponse getConsultation(UUID userId, Role role, UUID consultationId, String remoteAddress) {
        consultationAccessService.requireConsultationAccess(userId, role.name(), consultationId);

        Consultation consultation = consultationRepository.findById(consultationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Consultation not found."));

        auditLogService.record(userId, "CONSULTATION_OPENED", "CONSULTATION", consultationId, remoteAddress);
        return buildDetailResponse(consultation);
    }

    @Transactional(readOnly = true)
    public ConsultationDetailResponse getConsultationByAppointment(UUID userId, Role role, UUID appointmentId, String remoteAddress) {
        consultationAccessService.requireAppointmentMedicalAccess(userId, role.name(), appointmentId);

        Consultation consultation = consultationRepository.findByAppointmentId(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Consultation has not started yet."));

        auditLogService.record(userId, "CONSULTATION_OPENED", "CONSULTATION", consultation.getId(), remoteAddress);
        return buildDetailResponse(consultation);
    }

    @Transactional
    public ChatMessageDto sendChatMessage(UUID userId, Role role, UUID consultationId, String content) {
        consultationAccessService.requireConsultationAccess(userId, role.name(), consultationId);

        if (content == null || content.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message content is required.");
        }
        String trimmed = content.trim();
        if (trimmed.length() > 1000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Message must not exceed 1000 characters.");
        }

        Consultation consultation = consultationRepository.findById(consultationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Consultation not found."));

        if (consultation.getEndedAt() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Consultation has ended and is now read-only.");
        }

        ChatMessage chat = new ChatMessage();
        chat.setConsultationId(consultationId);
        chat.setSenderUserId(userId);
        chat.setMessageCiphertext(encryptionService.encrypt(trimmed));

        ChatMessage saved = chatMessageRepository.save(chat);
        ChatMessageDto dto = new ChatMessageDto(
                saved.getId(),
                saved.getConsultationId(),
                saved.getSenderUserId(),
                role.name(),
                trimmed,
                saved.getSentAt()
        );

        messagingTemplate.convertAndSend("/topic/consultations/" + consultationId + "/chat", dto);
        return dto;
    }

    private ConsultationDetailResponse buildDetailResponse(Consultation consultation) {
        Appointment appointment = appointmentRepository.findById(consultation.getAppointmentId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment not found."));
        Session session = sessionRepository.findById(appointment.getSessionId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Session not found."));
        Doctor doctor = doctorRepository.findById(session.getDoctorId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor not found."));
        Patient patient = patientRepository.findById(appointment.getPatientId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient not found."));

        List<ChatMessageDto> messages = chatMessageRepository.findByConsultationIdOrderBySentAtAsc(consultation.getId())
                .stream()
                .map(m -> {
                    String senderRole = userRepository.findById(m.getSenderUserId())
                            .map(UserAccount::getRole)
                            .orElse("UNKNOWN");
                    return new ChatMessageDto(
                            m.getId(),
                            m.getConsultationId(),
                            m.getSenderUserId(),
                            senderRole,
                            encryptionService.decrypt(m.getMessageCiphertext()),
                            m.getSentAt()
                    );
                })
                .toList();

        return new ConsultationDetailResponse(
                consultation.getId(),
                appointment.getId(),
                appointment.getBookingReference(),
                appointment.getAppointmentNumber(),
                appointment.getAppointmentStatus(),
                session.getSessionType(),
                session.getSessionDate(),
                session.getStartTime(),
                encryptionService.decrypt(doctor.getFullNameCiphertext()),
                doctor.getQualifications(),
                doctor.getSlmcRegistrationNo(),
                encryptionService.decrypt(patient.getFullNameCiphertext()),
                encryptionService.decrypt(appointment.getReasonCiphertext()),
                encryptionService.decrypt(consultation.getDiagnosisCiphertext()),
                encryptionService.decrypt(consultation.getAdviceCiphertext()),
                encryptionService.decrypt(consultation.getPrescriptionCiphertext()),
                consultation.getStartedAt(),
                consultation.getEndedAt(),
                messages
        );
    }

    public record ChatMessageDto(
            UUID id,
            UUID consultationId,
            UUID senderUserId,
            String senderRole,
            String message,
            OffsetDateTime sentAt
    ) {
    }

    public record ConsultationDetailResponse(
            UUID consultationId,
            UUID appointmentId,
            String bookingReference,
            short appointmentNumber,
            String appointmentStatus,
            String sessionType,
            LocalDate sessionDate,
            LocalTime startTime,
            String doctorName,
            String doctorQualifications,
            String doctorSlmc,
            String patientName,
            String reasonForVisit,
            String diagnosisSummary,
            String advice,
            String prescription,
            OffsetDateTime startedAt,
            OffsetDateTime endedAt,
            List<ChatMessageDto> messages
    ) {
    }
}
