package com.bluemoon.invoice.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.List;

public record CreateInvoiceRequest(
        @NotNull(message = "Apartment ID is required")
        Long apartmentId,

        @NotBlank(message = "Invoice number must not be blank")
        @Size(max = 50, message = "Invoice number must not exceed 50 characters")
        String invoiceNumber,

        @NotNull(message = "Billing period is required")
        LocalDate billingPeriod,

        @NotNull(message = "Issue date is required")
        LocalDate issueDate,

        @NotNull(message = "Due date is required")
        LocalDate dueDate,

        String notes,

        @NotEmpty(message = "Invoice must contain at least one fee item")
        List<@Valid InvoiceDetailRequest> details
) {
}
