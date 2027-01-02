package com.learnova.dto;

import com.learnova.model.User;

/** Directory-only projection; no phone, avatar, credential hash, or profile data. */
public record AdminUserSummary(Long id, String email, String fullName, String role, boolean isActive) {
    public static AdminUserSummary from(User user) {
        return new AdminUserSummary(user.getId(), user.getEmail(), user.getFullName(),
                user.getRole(), Boolean.TRUE.equals(user.getIsActive()));
    }
}
