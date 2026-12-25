package com.bluemoon.parking.dto;

import com.bluemoon.parking.entity.VehicleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateParkingSlotRequest(
        @NotNull(message = "Building ID is required")
        Long buildingId,
        @NotBlank(message = "Slot code is required")
        @Size(max = 30, message = "Slot code must not exceed 30 characters")
        String slotCode,
        @NotBlank(message = "Floor or zone is required")
        @Size(max = 50, message = "Floor or zone must not exceed 50 characters")
        String floorOrZone,
        @NotNull(message = "Supported vehicle type is required")
        VehicleType vehicleTypeSupported
) {
}
