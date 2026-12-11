package com.medichannel.auth.dto;

import java.util.UUID;

public record UserProfileSummary(
        UUID userId,
        String role,
        String email,
        String accountStatus,
        boolean mustChangePassword
) {
}
