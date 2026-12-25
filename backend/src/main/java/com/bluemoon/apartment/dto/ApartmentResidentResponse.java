package com.bluemoon.apartment.dto;

import com.bluemoon.apartment.entity.RelationType;
import com.bluemoon.apartment.entity.ResidencyStatus;

import java.time.Instant;
import java.time.LocalDate;

public record ApartmentResidentResponse(
        Long apartmentResidentId,
        Long apartmentId,
        Long residentId,
        String residentFullName,
        Long contractId,
        RelationType relationType,
        LocalDate moveInDate,
        LocalDate moveOutDate,
        ResidencyStatus residentStatus,
        Instant createdAt,
        Instant updatedAt
) {
}
