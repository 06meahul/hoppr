package com.hoppr.backend.user.dto;

import com.hoppr.backend.user.entity.User;

public record AuthResponse(
        String token,
        Long userId,
        String name,
        String email,
        User.Role role
) {
    public static AuthResponse of(String token, User user) {
        return new AuthResponse(token, user.getId(), user.getName(), user.getEmail(), user.getRole());
    }
}