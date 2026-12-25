package com.bluemoon.user.dto;

public record RoleResponse(
        Long roleId,
        String roleCode,
        String roleName,
        String description
) {
}
