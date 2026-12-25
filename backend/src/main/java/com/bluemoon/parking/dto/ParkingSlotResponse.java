package com.bluemoon.parking.dto;

import com.bluemoon.parking.entity.ParkingSlotStatus;
import com.bluemoon.parking.entity.VehicleType;

import java.time.Instant;

public record ParkingSlotResponse(
        Long parkingSlotId,
        Long buildingId,
        String buildingCode,
        String slotCode,
        String floorOrZone,
        VehicleType vehicleTypeSupported,
        ParkingSlotStatus status,
        Instant createdAt
) {
}
