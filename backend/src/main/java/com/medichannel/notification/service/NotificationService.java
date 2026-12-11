package com.medichannel.notification.service;

import com.medichannel.notification.entity.Notification;
import com.medichannel.notification.repository.NotificationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;

@Service
@SuppressWarnings("null")
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public NotificationService(
            NotificationRepository notificationRepository,
            SimpMessagingTemplate messagingTemplate) {
        this.notificationRepository = notificationRepository;
        this.messagingTemplate = messagingTemplate;
    }

    @Transactional
    public NotificationDto send(UUID userId, String type, String title, String body) {
        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setNotificationType(type);
        notification.setTitle(title);
        notification.setBody(body);

        Notification saved = notificationRepository.save(notification);
        NotificationDto dto = toDto(saved);
        messagingTemplate.convertAndSendToUser(userId.toString(), "/queue/notifications", dto);
        return dto;
    }

    @Transactional(readOnly = true)
    public List<NotificationDto> getMyNotifications(UUID userId) {
        return notificationRepository.findTop50ByUserIdOrderByCreatedAtDesc(userId)
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(UUID userId) {
        return notificationRepository.countByUserIdAndReadAtIsNull(userId);
    }

    @Transactional
    public void markRead(UUID userId, UUID notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Notification not found"));
        if (!notification.getUserId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot modify another user's notification");
        }
        if (notification.getReadAt() == null) {
            notification.setReadAt(OffsetDateTime.now(ZoneOffset.UTC));
            notificationRepository.save(notification);
        }
    }

    @Transactional
    public void markAllRead(UUID userId) {
        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        List<Notification> items = notificationRepository.findTop50ByUserIdOrderByCreatedAtDesc(userId);
        for (Notification n : items) {
            if (n.getReadAt() == null) {
                n.setReadAt(now);
            }
        }
        notificationRepository.saveAll(items);
    }

    private NotificationDto toDto(Notification n) {
        return new NotificationDto(
                n.getId(),
                n.getNotificationType(),
                n.getTitle(),
                n.getBody(),
                n.getReadAt(),
                n.getCreatedAt()
        );
    }

    public record NotificationDto(
            UUID id,
            String notificationType,
            String title,
            String body,
            OffsetDateTime readAt,
            OffsetDateTime createdAt
    ) {
    }
}
