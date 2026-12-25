package com.bluemoon.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AssignRoleRequest(
        @NotBlank(message = "Role code must not be blank")
        @Pattern(regexp = "^[A-Z][A-Z0-9_]*$", message = "Role code must be uppercase alphanumeric with underscores")
        String roleCode
) {
}
