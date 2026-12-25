package com.bluemoon.building.dto;

import com.bluemoon.building.entity.BuildingStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record BuildingResponse(
        Long buildingId,
        String buildingCode,
        String buildingName,
        String address,
        BuildingStatus status,
        int numberOfFloors,
        long totalApartments,
        long occupiedApartments,
        long vacantApartments,
        BigDecimal occupancyRate,
        Instant createdAt,
        Instant updatedAt
) {
}
