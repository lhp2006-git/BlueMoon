package com.bluemoon.apartment.dto;

import com.bluemoon.apartment.entity.ContractStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateContractRequest(
        @NotNull(message = "Apartment ID is required")
        Long apartmentId,

        @NotNull(message = "Lessor resident ID is required")
        Long lessorResidentId,

        @NotNull(message = "Tenant resident ID is required")
        Long tenantResidentId,

        @NotBlank(message = "Contract number must not be blank")
        @Size(max = 50, message = "Contract number must not exceed 50 characters")
        String contractNumber,

        @NotNull(message = "Start date is required")
        LocalDate startDate,

        @NotNull(message = "End date is required")
        LocalDate endDate,

        @NotNull(message = "Monthly rent is required")
        @DecimalMin(value = "0.00", message = "Monthly rent cannot be negative")
        BigDecimal monthlyRent,

        @DecimalMin(value = "0.00", message = "Deposit amount cannot be negative")
        BigDecimal depositAmount,

        ContractStatus contractStatus,

        String notes
) {
}
