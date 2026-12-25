package com.bluemoon.facility.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CreateFacilityBookingRequest(
        @NotNull(message = "facilityId is required")
        Long facilityId,
        @NotNull(message = "apartmentId is required")
        Long apartmentId,
        @NotNull(message = "startTime is required")
        Instant startTime,
        @NotNull(message = "endTime is required")
        Instant endTime,
        @NotNull(message = "attendeeCount is required")
        @Min(value = 1, message = "attendeeCount must be at least 1")
        Integer attendeeCount,
        @Size(max = 500, message = "Purpose must not exceed 500 characters")
        String purpose
) {
}
