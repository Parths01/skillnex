package com.learnova.dto;

import com.learnova.model.User;

import java.time.LocalDateTime;

public record UserResponse(
        Long id,
        String email,
        String fullName,
        String role,
        String phone,
        String avatarUrl,
        Boolean isActive,
        LocalDateTime createdAt) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                user.getPhone(),
                user.getAvatarUrl(),
                user.getIsActive(),
                user.getCreatedAt());
    }
}
