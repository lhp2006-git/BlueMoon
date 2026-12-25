package com.bluemoon.resident.dto;

import com.bluemoon.resident.entity.ResidentStatus;

import java.time.Instant;
import java.time.LocalDate;

public record ResidentResponse(
        Long residentId,
        Long userId,
        String fullName,
        String phone,
        String email,
        LocalDate dateOfBirth,
        ResidentStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
