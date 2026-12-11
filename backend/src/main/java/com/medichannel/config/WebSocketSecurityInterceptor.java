package com.medichannel.config;

import com.medichannel.auth.service.JwtService;
import com.medichannel.doctor.repository.DoctorRepository;
import com.medichannel.security.ConsultationAccessService;
import com.medichannel.user.entity.Role;
import com.medichannel.user.entity.UserAccount;
import com.medichannel.user.repository.UserAccountRepository;
import org.springframework.lang.NonNull;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;

import java.security.Principal;
import java.util.List;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Enforces JWT authentication on STOMP CONNECT and strict server-side
 * role + ownership + medical-privacy authorization on every SUBSCRIBE and SEND.
 */
@Component
@SuppressWarnings("null")
public class WebSocketSecurityInterceptor implements ChannelInterceptor {

    private static final Pattern CONSULTATION_TOPIC_PATTERN =
            Pattern.compile("^/topic/consultations/([0-9a-fA-F-]{36})(?:/.*)?$");
    private static final Pattern CONSULTATION_APP_PATTERN =
            Pattern.compile("^/app/consultations/([0-9a-fA-F-]{36})(?:/.*)?$");
    private static final Pattern SESSION_QUEUE_PATTERN =
            Pattern.compile("^/topic/(?:sessions/[0-9a-fA-F-]{36}/queue|queue/[0-9a-fA-F-]{36})$");
    private static final Pattern DOCTOR_TOPIC_PATTERN =
            Pattern.compile("^/topic/doctor/([0-9a-fA-F-]{36})(?:/.*)?$");

    private final JwtService jwtService;
    private final UserAccountRepository userRepository;
    private final DoctorRepository doctorRepository;
    private final ConsultationAccessService consultationAccessService;

    public WebSocketSecurityInterceptor(
            JwtService jwtService,
            UserAccountRepository userRepository,
            DoctorRepository doctorRepository,
            ConsultationAccessService consultationAccessService) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.doctorRepository = doctorRepository;
        this.consultationAccessService = consultationAccessService;
    }

    @Override
    public Message<?> preSend(@NonNull Message<?> message, @NonNull MessageChannel channel) {
        StompHeaderAccessor accessor =
                MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        if (accessor == null || accessor.getCommand() == null) {
            return message;
        }

        StompCommand command = accessor.getCommand();

        if (StompCommand.CONNECT.equals(command)) {
            handleConnect(accessor);
        } else if (StompCommand.SUBSCRIBE.equals(command)) {
            handleSubscribe(accessor);
        } else if (StompCommand.SEND.equals(command)) {
            handleSend(accessor);
        }

        return message;
    }

    private void handleConnect(StompHeaderAccessor accessor) {
        String authHeader = accessor.getFirstNativeHeader("Authorization");
        if (authHeader == null) {
            authHeader = accessor.getFirstNativeHeader("authorization");
        }

        // Guest connections (no Authorization header) are permitted only for public topics;
        // SUBSCRIBE/SEND enforce strict per-destination authorization.
        if (authHeader == null || authHeader.isBlank()) {
            return;
        }

        if (!authHeader.startsWith("Bearer ")) {
            throw new AccessDeniedException("Invalid Authorization header format.");
        }

        String token = authHeader.substring(7).trim();
        UUID userId;
        try {
            userId = jwtService.extractUserId(token);
        } catch (RuntimeException ex) {
            throw new AccessDeniedException("Invalid WebSocket authentication token.");
        }

        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new AccessDeniedException("User account not found."));

        if (!"ACTIVE".equals(user.getAccountStatus()) || !jwtService.isTokenValid(token, userId)) {
            throw new AccessDeniedException("WebSocket authentication rejected.");
        }

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        userId.toString(),
                        null,
                        List.of(new SimpleGrantedAuthority(Role.fromString(user.getRole()).authority()))
                );
        accessor.setUser(authentication);
    }

    private void handleSubscribe(StompHeaderAccessor accessor) {
        String destination = normalizeDestination(accessor.getDestination());

        // 1. Public live session availability / public notices: Guest and any role allowed
        if (destination.startsWith("/topic/public/")) {
            return;
        }

        // All other destinations require an active authenticated user
        AuthenticatedUser user = requireActiveUser(accessor.getUser());

        // 2. Private per-user notifications
        if (destination.startsWith("/user/queue/")) {
            return;
        }

        // 3. Live session queue updates (authenticated users)
        if (SESSION_QUEUE_PATTERN.matcher(destination).matches()) {
            return;
        }

        // 4. Consultation room / chat / typing (strictly patient CUSTOMER or treating DOCTOR; NEVER ADMIN/MANAGER)
        Matcher consultationMatcher = CONSULTATION_TOPIC_PATTERN.matcher(destination);
        if (consultationMatcher.matches()) {
            UUID consultationId = parseUuid(consultationMatcher.group(1));
            consultationAccessService.requireConsultationAccess(user.userId(), user.role().name(), consultationId);
            return;
        }

        // 5. Doctor-specific channel
        Matcher doctorMatcher = DOCTOR_TOPIC_PATTERN.matcher(destination);
        if (doctorMatcher.matches()) {
            if (user.role() != Role.DOCTOR) {
                throw new AccessDeniedException("Only doctors can subscribe to doctor channels.");
            }
            UUID targetDoctorId = parseUuid(doctorMatcher.group(1));
            boolean ownsDoctorProfile = doctorRepository.findByUserId(user.userId())
                    .map(d -> d.getId().equals(targetDoctorId))
                    .orElse(false);
            if (!ownsDoctorProfile) {
                throw new AccessDeniedException("Cannot subscribe to another doctor's channel.");
            }
            return;
        }

        // 6. Manager-only channels
        if (destination.startsWith("/topic/manager/")) {
            if (user.role() != Role.MANAGER) {
                throw new AccessDeniedException("Only managers can subscribe to manager channels.");
            }
            return;
        }

        // 7. Admin-only channels
        if (destination.startsWith("/topic/admin/")) {
            if (user.role() != Role.ADMIN) {
                throw new AccessDeniedException("Only administrators can subscribe to admin channels.");
            }
            return;
        }

        throw new AccessDeniedException("WebSocket subscription to destination is not permitted.");
    }

    private void handleSend(StompHeaderAccessor accessor) {
        String destination = normalizeDestination(accessor.getDestination());
        AuthenticatedUser user = requireActiveUser(accessor.getUser());

        // 1. Consultation chat / typing (strictly patient CUSTOMER or treating DOCTOR; NEVER ADMIN/MANAGER)
        Matcher consultationMatcher = CONSULTATION_APP_PATTERN.matcher(destination);
        if (consultationMatcher.matches()) {
            UUID consultationId = parseUuid(consultationMatcher.group(1));
            consultationAccessService.requireConsultationAccess(user.userId(), user.role().name(), consultationId);
            return;
        }

        // 2. Role-scoped application destinations
        if (destination.startsWith("/app/customer/")) {
            requireRole(user, Role.CUSTOMER);
            return;
        }
        if (destination.startsWith("/app/doctor/")) {
            requireRole(user, Role.DOCTOR);
            return;
        }
        if (destination.startsWith("/app/manager/")) {
            requireRole(user, Role.MANAGER);
            return;
        }
        if (destination.startsWith("/app/admin/")) {
            requireRole(user, Role.ADMIN);
            return;
        }

        throw new AccessDeniedException("WebSocket message destination is not permitted.");
    }

    private AuthenticatedUser requireActiveUser(Principal principal) {
        if (!(principal instanceof Authentication auth) || !auth.isAuthenticated()) {
            throw new AccessDeniedException("Authentication is required for this WebSocket operation.");
        }

        UUID userId;
        try {
            userId = UUID.fromString(auth.getName());
        } catch (IllegalArgumentException ex) {
            throw new AccessDeniedException("Invalid WebSocket user principal.");
        }

        UserAccount user = userRepository.findById(userId)
                .orElseThrow(() -> new AccessDeniedException("User account not found."));

        if (!"ACTIVE".equals(user.getAccountStatus())) {
            throw new AccessDeniedException("Account is not active.");
        }

        return new AuthenticatedUser(user.getId(), Role.fromString(user.getRole()));
    }

    private void requireRole(AuthenticatedUser user, Role expectedRole) {
        if (user.role() != expectedRole) {
            throw new AccessDeniedException("Insufficient permissions for this WebSocket destination.");
        }
    }

    private String normalizeDestination(String destination) {
        if (destination == null || destination.isBlank() || destination.contains("..") || destination.contains("//")) {
            throw new AccessDeniedException("Invalid WebSocket destination.");
        }
        return destination.trim();
    }

    private UUID parseUuid(String raw) {
        try {
            return UUID.fromString(raw);
        } catch (IllegalArgumentException ex) {
            throw new AccessDeniedException("Invalid resource identifier in WebSocket destination.");
        }
    }

    private record AuthenticatedUser(UUID userId, Role role) {
    }
}
