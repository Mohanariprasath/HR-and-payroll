package com.workpulse.erp.auth.dto;

/**
 * Returned after successful registration or login with a ready-to-use Bearer JWT.
 */
public record AuthResponse(
        String token,
        String tokenType,
        long expiresInMs,
        UserProfileResponse user
) {
    public static AuthResponse bearer(String token, long expiresInMs, UserProfileResponse user) {
        return new AuthResponse(token, "Bearer", expiresInMs, user);
    }
}
