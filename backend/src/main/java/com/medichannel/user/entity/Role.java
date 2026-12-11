package com.medichannel.user.entity;

/**
 * The four authenticated system roles.
 * Guest access represents unauthenticated visitors and has no persisted role.
 */
public enum Role {
    CUSTOMER,
    DOCTOR,
    MANAGER,
    ADMIN;

    public static Role fromString(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Role is required");
        }
        return Role.valueOf(value.trim().toUpperCase(java.util.Locale.ROOT));
    }

    public String authority() {
        return "ROLE_" + name();
    }
}
