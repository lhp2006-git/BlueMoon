package com.bluemoon.auth.dto;

public record BuildingRoleDto(
        Long buildingId,
        String buildingCode,
        String roleCode
) {
}
