package com.bluemoon.parking.dto;

import com.bluemoon.parking.entity.VehicleStatus;
import com.bluemoon.parking.entity.VehicleType;

import java.time.Instant;

public record VehicleResponse(
        Long vehicleId,
        Long residentId,
        String residentName,
        VehicleType vehicleType,
        String licensePlate,
        String brandModel,
        VehicleStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
