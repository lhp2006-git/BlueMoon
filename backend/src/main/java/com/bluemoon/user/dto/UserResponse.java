package com.bluemoon.user.dto;

import com.bluemoon.user.entity.UserStatus;

import java.time.Instant;

public record UserResponse(
        Long userId,
        String email,
        String fullName,
        String phone,
        UserStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
