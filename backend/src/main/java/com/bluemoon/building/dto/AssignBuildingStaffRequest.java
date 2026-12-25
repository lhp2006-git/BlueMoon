package com.bluemoon.building.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record AssignBuildingStaffRequest(
        @NotNull(message = "User ID is required")
        Long userId,

        @NotBlank(message = "Role code must not be blank")
        @Pattern(regexp = "^(MANAGER|ACCOUNTANT)$", message = "Building staff role must be MANAGER or ACCOUNTANT")
        String roleCode
) {
}
