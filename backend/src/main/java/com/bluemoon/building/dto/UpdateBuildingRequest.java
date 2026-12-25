package com.bluemoon.building.dto;

import com.bluemoon.building.entity.BuildingStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record UpdateBuildingRequest(
        @NotBlank(message = "Building code must not be blank")
        @Size(max = 30, message = "Building code must not exceed 30 characters")
        @Pattern(regexp = "^[A-Za-z0-9][A-Za-z0-9_-]*$", message = "Building code format is invalid")
        String buildingCode,

        @NotBlank(message = "Building name must not be blank")
        @Size(max = 150, message = "Building name must not exceed 150 characters")
        String buildingName,

        @NotBlank(message = "Address must not be blank")
        @Size(max = 255, message = "Address must not exceed 255 characters")
        String address,

        @NotNull(message = "Building status is required")
        BuildingStatus status
) {
}
