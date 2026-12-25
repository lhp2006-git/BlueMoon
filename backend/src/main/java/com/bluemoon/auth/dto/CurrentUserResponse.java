package com.bluemoon.auth.dto;

import com.bluemoon.user.entity.UserStatus;

import java.util.List;

public record CurrentUserResponse(
        Long userId,
        String email,
        String fullName,
        String phone,
        UserStatus status,
        List<String> roles,
        List<BuildingRoleDto> buildingRoles
) {
}
