
package com.medichannel.security;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.Locale;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class HmacService {

    private static final String ALGORITHM = "HmacSHA256";

    private final SecretKeySpec secretKey;

    public HmacService(
            @Value("${app.security.hmac-key}") String encodedKey) {

        byte[] keyBytes = java.util.Base64.getDecoder()
                .decode(encodedKey);

        if (keyBytes.length < 32) {
            throw new IllegalArgumentException(
                    "HMAC key must contain at least 32 bytes."
            );
        }

        this.secretKey = new SecretKeySpec(
                keyBytes,
                ALGORITHM
        );
    }

    public String generateHmac(String value) {

        if (value == null) {
            return null;
        }

        try {
            String normalizedValue = value.trim()
                    .replaceAll("\\s+", " ")
                    .toLowerCase(Locale.ROOT);

            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(secretKey);

            byte[] hash = mac.doFinal(
                    normalizedValue.getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (Exception e) {
            throw new IllegalStateException(
                    "HMAC generation failed.", e
            );
        }
    }
}
