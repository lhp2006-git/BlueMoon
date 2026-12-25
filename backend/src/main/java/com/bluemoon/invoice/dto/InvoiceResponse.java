package com.bluemoon.invoice.dto;

import com.bluemoon.invoice.entity.InvoiceStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record InvoiceResponse(
        Long invoiceId,
        Long apartmentId,
        String invoiceNumber,
        LocalDate billingPeriod,
        LocalDate issueDate,
        LocalDate dueDate,
        BigDecimal totalAmount,
        BigDecimal paidAmount,
        BigDecimal remainingAmount,
        InvoiceStatus invoiceStatus,
        String notes,
        List<InvoiceDetailResponse> details,
        Instant createdAt,
        Instant updatedAt
) {
}
