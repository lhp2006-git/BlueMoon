package com.bluemoon.invoice.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record InvoiceDetailRequest(
        @NotNull(message = "Fee type ID is required")
        Long feeTypeId,

        @NotNull(message = "Quantity is required")
        @DecimalMin(value = "0.00", message = "Quantity cannot be negative")
        BigDecimal quantity,

        @Size(max = 500, message = "Description must not exceed 500 characters")
        String description
) {
}
