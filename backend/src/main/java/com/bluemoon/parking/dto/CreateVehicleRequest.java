package com.bluemoon.parking.dto;

import com.bluemoon.parking.entity.VehicleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateVehicleRequest(
        Long residentId,
        @NotNull(message = "Vehicle type is required")
        VehicleType vehicleType,
        @NotBlank(message = "License plate is required")
        @Size(max = 30, message = "License plate must not exceed 30 characters")
        String licensePlate,
        @Size(max = 100, message = "Brand/model must not exceed 100 characters")
        String brandModel
) {
}
