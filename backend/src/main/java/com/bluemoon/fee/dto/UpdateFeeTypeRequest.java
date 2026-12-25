package com.bluemoon.fee.dto;

import com.bluemoon.fee.entity.FeeCalculationMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record UpdateFeeTypeRequest(
        @NotBlank(message = "Fee name must not be blank")
        @Size(max = 150, message = "Fee name must not exceed 150 characters")
        String feeName,

        @Size(max = 500, message = "Description must not exceed 500 characters")
        String description,

        @NotNull(message = "Calculation method is required")
        FeeCalculationMethod calculationMethod,

        @NotNull(message = "Unit price is required")
        @DecimalMin(value = "0.00", message = "Unit price cannot be negative")
        BigDecimal unitPrice,

        @NotNull(message = "Effective-from date is required")
        LocalDate effectiveFrom,

        LocalDate effectiveTo,

        Boolean isActive
) {
}
