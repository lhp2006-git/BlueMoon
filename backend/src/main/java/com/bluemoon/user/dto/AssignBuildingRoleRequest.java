package com.bluemoon.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record AssignBuildingRoleRequest(
        @NotNull(message = "Building ID is required")
        Long buildingId,

        @NotBlank(message = "Role code must not be blank")
        @Pattern(regexp = "^(MANAGER|ACCOUNTANT)$", message = "Building-scoped role must be MANAGER or ACCOUNTANT")
        String roleCode
) {
}
