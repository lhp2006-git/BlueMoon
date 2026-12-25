package com.bluemoon.parking.dto;

import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public record CreateParkingAssignmentRequest(
        @NotNull(message = "Vehicle ID is required")
        Long vehicleId,
        @NotNull(message = "Parking slot ID is required")
        Long parkingSlotId,
        @NotNull(message = "Valid from timestamp is required")
        Instant validFrom,
        Instant validTo
) {
}
