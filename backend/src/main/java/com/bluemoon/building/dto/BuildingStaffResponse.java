package com.bluemoon.building.dto;

import java.time.Instant;

public record BuildingStaffResponse(
        Long buildingId,
        Long userId,
        String email,
        String fullName,
        String roleCode,
        Instant assignedAt
) {
}
