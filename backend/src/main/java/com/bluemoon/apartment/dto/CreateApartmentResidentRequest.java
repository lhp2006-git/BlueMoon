package com.bluemoon.apartment.dto;

import com.bluemoon.apartment.entity.RelationType;
import com.bluemoon.apartment.entity.ResidencyStatus;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

public record CreateApartmentResidentRequest(
        @NotNull(message = "Resident ID is required")
        Long residentId,

        Long contractId,

        @NotNull(message = "Relation type is required")
        RelationType relationType,

        @NotNull(message = "Move-in date is required")
        LocalDate moveInDate,

        LocalDate moveOutDate,

        ResidencyStatus residentStatus
) {
}
