package com.bluemoon.facility.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateFacilityRequest(
        Long buildingId,
        @NotBlank(message = "Facility name is required")
        @Size(max = 150, message = "Facility name must not exceed 150 characters")
        String name,
        String description,
        @Size(max = 255, message = "Location must not exceed 255 characters")
        String location,
        @NotNull(message = "Capacity is required")
        @Min(value = 1, message = "Capacity must be at least 1")
        Integer capacity,
        Boolean bookingRequired
) {
}
