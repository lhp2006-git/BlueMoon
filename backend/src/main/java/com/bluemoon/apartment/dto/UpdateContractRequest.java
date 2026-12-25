package com.bluemoon.apartment.dto;

import com.bluemoon.apartment.entity.ContractStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateContractRequest(
        @NotNull(message = "Start date is required")
        LocalDate startDate,

        @NotNull(message = "End date is required")
        LocalDate endDate,

        @NotNull(message = "Monthly rent is required")
        @DecimalMin(value = "0.00", message = "Monthly rent cannot be negative")
        BigDecimal monthlyRent,

        @DecimalMin(value = "0.00", message = "Deposit amount cannot be negative")
        BigDecimal depositAmount,

        @NotNull(message = "Contract status is required")
        ContractStatus contractStatus,

        String notes
) {
}
