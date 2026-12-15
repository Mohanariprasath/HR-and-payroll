package com.workpulse.erp.auth.dto;

import com.workpulse.erp.auth.Role;
import com.workpulse.erp.auth.User;

import java.time.LocalDateTime;

/**
 * Safe public representation of a user account (never exposes password hashes).
 */
public record UserProfileResponse(
        Long id,
        String fullName,
        String email,
        Role role,
        boolean active,
        LocalDateTime createdAt
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                user.getRole(),
                user.isActive(),
                user.getCreatedAt()
        );
    }
}
