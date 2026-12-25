package com.bluemoon.parking.dto;

import com.bluemoon.parking.entity.ParkingAssignmentStatus;
import com.bluemoon.parking.entity.VehicleType;

import java.time.Instant;

public record ParkingAssignmentResponse(
        Long assignmentId,
        Long vehicleId,
        String licensePlate,
        VehicleType vehicleType,
        Long parkingSlotId,
        String slotCode,
        String floorOrZone,
        Instant validFrom,
        Instant validTo,
        ParkingAssignmentStatus status,
        Long approvedByUserId,
        Instant createdAt
) {
}
