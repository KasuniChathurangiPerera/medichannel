package com.medichannel.realtime;

import com.medichannel.session.entity.Session;
import com.medichannel.session.repository.SessionRepository;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Publishes non-medical live session availability and queue status updates over STOMP.
 */
@Service
public class LiveBroadcastService {

    private final SimpMessagingTemplate messagingTemplate;
    private final SessionRepository sessionRepository;

    public LiveBroadcastService(
            SimpMessagingTemplate messagingTemplate,
            SessionRepository sessionRepository) {
        this.messagingTemplate = messagingTemplate;
        this.sessionRepository = sessionRepository;
    }

    public void broadcastSessionUpdate(Session session) {
        if (session == null || session.getId() == null) {
            return;
        }
        int bookedCount = (int) sessionRepository.countBookedAppointments(session.getId());
        int availableCount = Math.max(0, session.getMaxPatients() - bookedCount);

        SessionLiveUpdate update = new SessionLiveUpdate(
                session.getId(),
                session.getStatus(),
                bookedCount,
                availableCount,
                session.getMaxPatients(),
                session.getNowServingNumber(),
                session.getDelayMinutes()
        );

        messagingTemplate.convertAndSend("/topic/public/sessions/" + session.getId(), update);
        messagingTemplate.convertAndSend("/topic/public/sessions", update);
        messagingTemplate.convertAndSend("/topic/sessions/" + session.getId() + "/queue", update);
    }

    public record SessionLiveUpdate(
            UUID sessionId,
            String sessionStatus,
            int bookedAppointments,
            int availableAppointments,
            int maxPatients,
            short nowServingNumber,
            int delayMinutes
    ) {
    }
}
