
package com.medichannel.auth.dto;

import java.util.UUID;

public record AuthResponse(

        String accessToken,

        String tokenType,

        long expiresIn,

        UUID userId,

        String role,

        boolean mustChangePassword

) {
}
