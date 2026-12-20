package com.hoppr.backend.user.dto;

import com.hoppr.backend.user.entity.User;

import java.time.Instant;

public record UserProfileResponse(
        Long id,
        String name,
        String email,
        User.Role role,
        Instant createdAt
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getRole(),
                user.getCreatedAt()
        );
    }
}