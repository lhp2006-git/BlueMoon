package com.bluemoon.apartment.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateOwnershipRequest(
        @NotNull(message = "Apartment ID is required")
        Long apartmentId,

        @NotNull(message = "Resident ID is required")
        Long residentId,

        @NotNull(message = "Ownership share is required")
        @DecimalMin(value = "0.01", message = "Ownership share must be greater than 0")
        @DecimalMax(value = "100.00", message = "Ownership share must not exceed 100")
        BigDecimal ownershipShare,

        @NotNull(message = "Valid-from date is required")
        LocalDate validFrom,

        LocalDate validTo
) {
}
