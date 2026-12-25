package com.bluemoon.invoice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record AddInvoiceDetailRequest(
        @NotNull(message = "Fee type ID is required")
        Long feeTypeId,

        @DecimalMin(value = "0.00", message = "Quantity cannot be negative")
        BigDecimal quantity,

        @DecimalMin(value = "0.00", message = "Previous meter reading cannot be negative")
        BigDecimal previousReading,

        @DecimalMin(value = "0.00", message = "Current meter reading cannot be negative")
        BigDecimal currentReading,

        @Size(max = 500, message = "Description must not exceed 500 characters")
        String description
) {
}
