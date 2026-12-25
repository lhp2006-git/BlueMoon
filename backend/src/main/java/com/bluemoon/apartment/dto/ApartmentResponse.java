package com.bluemoon.apartment.dto;

import com.bluemoon.apartment.entity.ApartmentStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record ApartmentResponse(
        Long apartmentId,
        Long buildingId,
        String buildingCode,
        String buildingName,
        String apartmentCode,
        Integer floorNumber,
        BigDecimal areaM2,
        Integer bedroomCount,
        ApartmentStatus status,
        long currentResidentCount,
        Instant createdAt,
        Instant updatedAt
) {
}
