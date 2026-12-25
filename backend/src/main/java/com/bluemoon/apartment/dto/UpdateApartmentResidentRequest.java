package com.bluemoon.apartment.dto;

import com.bluemoon.apartment.entity.RelationType;
import com.bluemoon.apartment.entity.ResidencyStatus;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record UpdateApartmentResidentRequest(
        Long contractId,

        @NotNull(message = "Relation type is required")
        RelationType relationType,

        @NotNull(message = "Move-in date is required")
        LocalDate moveInDate,

        LocalDate moveOutDate,

        @NotNull(message = "Resident status is required")
        ResidencyStatus residentStatus
) {
}
