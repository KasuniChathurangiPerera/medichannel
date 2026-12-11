package com.medichannel.appointment.service;

import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.medichannel.appointment.dto.AppointmentResponse;
import com.medichannel.appointment.entity.Appointment;
import com.medichannel.appointment.repository.AppointmentRepository;
import com.medichannel.consultation.entity.Consultation;
import com.medichannel.consultation.repository.ConsultationRepository;
import com.medichannel.doctor.entity.Doctor;
import com.medichannel.doctor.repository.DoctorRepository;
import com.medichannel.feedback.repository.FeedbackRepository;
import com.medichannel.patient.entity.Patient;
import com.medichannel.patient.repository.PatientRepository;
import com.medichannel.realtime.LiveBroadcastService;
import com.medichannel.room.entity.Room;
import com.medichannel.room.repository.RoomRepository;
import com.medichannel.security.EncryptionService;
import com.medichannel.session.entity.Session;
import com.medichannel.session.repository.SessionRepository;

@Service
public class AppointmentService {

    private static final ZoneId SRI_LANKA_ZONE = ZoneId.of("Asia/Colombo");

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final SessionRepository sessionRepository;
    private final DoctorRepository doctorRepository;
    private final RoomRepository roomRepository;
    private final ConsultationRepository consultationRepository;
    private final FeedbackRepository feedbackRepository;
    private final EncryptionService encryptionService;
    private final LiveBroadcastService liveBroadcastService;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            PatientRepository patientRepository,
            SessionRepository sessionRepository,
            DoctorRepository doctorRepository,
            RoomRepository roomRepository,
            ConsultationRepository consultationRepository,
            FeedbackRepository feedbackRepository,
            EncryptionService encryptionService,
            LiveBroadcastService liveBroadcastService) {

        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.sessionRepository = sessionRepository;
        this.doctorRepository = doctorRepository;
        this.roomRepository = roomRepository;
        this.consultationRepository = consultationRepository;
        this.feedbackRepository = feedbackRepository;
        this.encryptionService = encryptionService;
        this.liveBroadcastService = liveBroadcastService;
    }

    @Transactional
    public BookingResult bookAppointment(
            UUID authenticatedUserId,
            UUID sessionId,
            String reason) {

        if (reason == null || reason.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment reason is required.");
        }

        Patient patient = patientRepository.findByUserId(authenticatedUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient profile was not found."));

        BookingResult result = bookForPatient(patient, sessionId, reason);
        sessionRepository.findById(sessionId).ifPresent(liveBroadcastService::broadcastSessionUpdate);
        return result;
    }

    @Transactional
    public BookingResult bookForPatient(
            Patient patient,
            UUID sessionId,
            String reason) {

        Session session = sessionRepository.findByIdForBooking(sessionId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Session was not found."));

        if (!"OPEN".equals(session.getStatus()) && !"IN_PROGRESS".equals(session.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This session is not currently open for booking.");
        }

        int cutoffMinutes;
        if ("PHYSICAL".equals(session.getSessionType())) {
            cutoffMinutes = 60;
        } else if ("ONLINE".equals(session.getSessionType())) {
            cutoffMinutes = 30;
        } else {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Invalid session type.");
        }

        LocalDateTime now = LocalDateTime.now(SRI_LANKA_ZONE);
        LocalDateTime sessionStart = LocalDateTime.of(session.getSessionDate(), session.getStartTime());
        LocalDateTime bookingCutoff = sessionStart.minusMinutes(cutoffMinutes);

        if (!now.isBefore(bookingCutoff)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The booking cut-off time has passed.");
        }

        boolean alreadyBooked = appointmentRepository.existsBySessionIdAndPatientIdAndAppointmentStatusNot(
                sessionId, patient.getId(), "CANCELLED"
        );
        if (alreadyBooked) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You already have an active appointment for this session.");
        }

        long bookedCount = appointmentRepository.countBySessionIdAndAppointmentStatusNot(sessionId, "CANCELLED");
        if (bookedCount >= session.getMaxPatients()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This session is fully booked.");
        }

        int lastNumber = appointmentRepository.findFirstBySessionIdOrderByAppointmentNumberDesc(sessionId)
                .map(appointment -> (int) appointment.getAppointmentNumber())
                .orElse(0);

        int nextNumber = lastNumber + 1;
        if (nextNumber > session.getMaxPatients() || nextNumber > Short.MAX_VALUE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "No more appointment numbers are available.");
        }

        String bookingReference = "MC-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();

        LocalDateTime estimatedTime = sessionStart
                .plusMinutes((long) (nextNumber - 1) * session.getMinutesPerPatient())
                .plusMinutes(session.getDelayMinutes());

        Appointment appointment = new Appointment();
        appointment.setSessionId(sessionId);
        appointment.setPatientId(patient.getId());
        appointment.setAppointmentNumber((short) nextNumber);
        appointment.setBookingReference(bookingReference);
        appointment.setReasonCiphertext(encryptionService.encrypt(reason.trim()));
        appointment.setAppointmentStatus("BOOKED");
        appointment.setPaymentStatus("PENDING");
        appointment.setPaymentMethod(null);
        appointment.setBookedAt(OffsetDateTime.now(SRI_LANKA_ZONE));

        Appointment savedAppointment = appointmentRepository.saveAndFlush(appointment);

        String roomName = null;
        if (session.getRoomId() != null) {
            roomName = roomRepository.findById(session.getRoomId()).map(Room::getRoomName).orElse(null);
        }

        return new BookingResult(
                savedAppointment.getId(),
                sessionId,
                savedAppointment.getAppointmentNumber(),
                bookingReference,
                savedAppointment.getAppointmentStatus(),
                savedAppointment.getPaymentStatus(),
                estimatedTime,
                session.getSessionType(),
                session.getRoomId(),
                roomName,
                session.getFeeLkr()
        );
    }

    @Transactional(readOnly = true)
    public List<AppointmentResponse> getMyAppointments(UUID authenticatedUserId) {

        Patient patient = patientRepository.findByUserId(authenticatedUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient profile was not found."));

        List<Appointment> appointments = appointmentRepository.findByPatientIdOrderByBookedAtDesc(patient.getId());
        List<AppointmentResponse> responses = new ArrayList<>();

        for (Appointment appointment : appointments) {
            UUID appointmentSessionId = appointment.getSessionId();
            if (appointmentSessionId == null) {
                continue;
            }

            Session session = sessionRepository.findById(appointmentSessionId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment session was not found."));

            Doctor doctor = doctorRepository.findById(session.getDoctorId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor was not found."));

            String doctorName = encryptionService.decrypt(doctor.getFullNameCiphertext());

            Room room = session.getRoomId() != null
                    ? roomRepository.findById(session.getRoomId()).orElse(null)
                    : null;

            LocalDateTime sessionStart = LocalDateTime.of(session.getSessionDate(), session.getStartTime());
            LocalDateTime estimatedTime = sessionStart
                    .plusMinutes((long) (appointment.getAppointmentNumber() - 1) * session.getMinutesPerPatient())
                    .plusMinutes(session.getDelayMinutes());

            int patientsBeforeMe = 0;
            if (!"CANCELLED".equals(appointment.getAppointmentStatus())
                    && !"COMPLETED".equals(appointment.getAppointmentStatus())
                    && !"NO_SHOW".equals(appointment.getAppointmentStatus())) {
                patientsBeforeMe = appointmentRepository.countPatientsBeforeMe(
                        appointment.getSessionId(), appointment.getAppointmentNumber()
                );
            }

            Consultation consultation = consultationRepository.findByAppointmentId(appointment.getId()).orElse(null);
            boolean hasFeedback = feedbackRepository.existsByAppointmentId(appointment.getId());

            responses.add(new AppointmentResponse(
                    appointment.getId(),
                    appointment.getSessionId(),
                    appointment.getAppointmentNumber(),
                    appointment.getBookingReference(),
                    appointment.getAppointmentStatus(),
                    appointment.getPaymentStatus(),
                    appointment.getBookedAt(),
                    session.getSessionDate(),
                    session.getStartTime(),
                    estimatedTime,
                    session.getSessionType(),
                    session.getRoomId(),
                    room != null ? room.getRoomName() : null,
                    room != null ? room.getLocationNote() : null,
                    session.getFeeLkr(),
                    session.getNowServingNumber(),
                    patientsBeforeMe,
                    doctorName,
                    session.getStatus(),
                    session.getDelayMinutes(),
                    consultation != null ? consultation.getId() : null,
                    consultation != null && consultation.getEndedAt() != null,
                    hasFeedback,
                    encryptionService.decrypt(appointment.getReasonCiphertext())
            ));
        }

        return responses;
    }

    @Transactional
    public CancellationResult cancelAppointment(UUID authenticatedUserId, UUID appointmentId) {
        Patient patient = patientRepository.findByUserId(authenticatedUserId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient profile was not found."));

        if (appointmentId == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Appointment ID is required.");
        }

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment was not found."));

        if (!patient.getId().equals(appointment.getPatientId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not allowed to cancel this appointment.");
        }

        if (!"BOOKED".equals(appointment.getAppointmentStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only booked appointments can be cancelled.");
        }

        if (!"PENDING".equals(appointment.getPaymentStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only unpaid appointments can be cancelled.");
        }

        Session session = sessionRepository.findById(appointment.getSessionId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Appointment session was not found."));

        LocalDateTime sessionStart = LocalDateTime.of(session.getSessionDate(), session.getStartTime());
        LocalDateTime cancellationCutoff = sessionStart.minusHours(3);
        LocalDateTime now = LocalDateTime.now(SRI_LANKA_ZONE);

        if (now.isAfter(cancellationCutoff)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Appointments can only be cancelled at least 3 hours before the session."
            );
        }

        OffsetDateTime cancelledAt = OffsetDateTime.now(SRI_LANKA_ZONE);
        appointment.setAppointmentStatus("CANCELLED");
        appointment.setCancelledAt(cancelledAt);

        Appointment savedAppointment = appointmentRepository.saveAndFlush(appointment);
        liveBroadcastService.broadcastSessionUpdate(session);

        return new CancellationResult(
                savedAppointment.getId(),
                savedAppointment.getAppointmentStatus(),
                savedAppointment.getCancelledAt()
        );
    }

    public record BookingResult(
            UUID appointmentId,
            UUID sessionId,
            short appointmentNumber,
            String bookingReference,
            String appointmentStatus,
            String paymentStatus,
            LocalDateTime estimatedTime,
            String sessionType,
            UUID roomId,
            String roomName,
            java.math.BigDecimal feeLkr
    ) {
    }

    public record CancellationResult(
            UUID appointmentId,
            String appointmentStatus,
            OffsetDateTime cancelledAt
    ) {
    }
}
