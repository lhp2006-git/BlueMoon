package com.bluemoon.facility.dto;

import com.bluemoon.facility.entity.FacilityStatus;

import java.time.Instant;

public record FacilityResponse(
        Long facilityId,
        Long buildingId,
        String buildingName,
        String name,
        String description,
        String location,
        Integer capacity,
        boolean bookingRequired,
        FacilityStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
