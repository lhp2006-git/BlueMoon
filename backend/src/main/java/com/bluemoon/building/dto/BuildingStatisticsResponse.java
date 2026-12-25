package com.bluemoon.building.dto;

import java.math.BigDecimal;

public record BuildingStatisticsResponse(
        Long buildingId,
        int numberOfFloors,
        long totalApartments,
        long occupiedApartments,
        long vacantApartments,
        long maintenanceApartments,
        BigDecimal occupancyRate
) {
    public static BuildingStatisticsResponse empty(Long buildingId) {
        return new BuildingStatisticsResponse(
                buildingId,
                0,
                0L,
                0L,
                0L,
                0L,
                BigDecimal.ZERO.setScale(2)
        );
    }
}
