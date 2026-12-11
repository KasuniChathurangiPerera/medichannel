
package com.medichannel.auth.service;

import java.util.Date;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

@Service
public class JwtService {

    private static final long EXPIRATION_MILLIS = 15 * 60 * 1000L;

    private final SecretKey signingKey;

    public JwtService(
            @Value("${app.security.jwt-secret}") String jwtSecret) {

        byte[] keyBytes = Decoders.BASE64.decode(jwtSecret);

        if (keyBytes.length < 32) {
            throw new IllegalArgumentException(
                    "JWT secret must contain at least 32 bytes"
            );
        }

        this.signingKey = Keys.hmacShaKeyFor(keyBytes);
    }

    public String generateToken(UUID userId, String role) {

        Date now = new Date();
        Date expiration = new Date(
                now.getTime() + EXPIRATION_MILLIS
        );

        return Jwts.builder()
                .subject(userId.toString())
                .claim("role", role)
                .issuedAt(now)
                .expiration(expiration)
                .signWith(signingKey)
                .compact();
    }

    public UUID extractUserId(String token) {

        Claims claims = extractAllClaims(token);

        return UUID.fromString(claims.getSubject());
    }

    public String extractRole(String token) {

        Claims claims = extractAllClaims(token);

        return claims.get("role", String.class);
    }

    public boolean isTokenValid(String token, UUID userId) {

        try {
            Claims claims = extractAllClaims(token);

            UUID tokenUserId = UUID.fromString(
                    claims.getSubject()
            );

            return tokenUserId.equals(userId)
                    && claims.getExpiration().after(new Date());

        } catch (JwtException | IllegalArgumentException ex) {
            return false;
        }
    }

    private Claims extractAllClaims(String token) {

        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public long getExpirationMillis() {
        return EXPIRATION_MILLIS;
    }
}
