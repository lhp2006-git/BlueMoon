package com.bluemoon.invoice.dto;

import com.bluemoon.invoice.entity.InvoiceStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record ApartmentDebtResponse(
        Long apartmentId,
        BigDecimal totalInvoicedAmount,
        BigDecimal totalConfirmedPaidAmount,
        BigDecimal totalRemainingDebt,
        BigDecimal overdueDebtAmount,
        int unpaidInvoiceCount,
        int overdueInvoiceCount,
        List<InvoiceDebtItem> unpaidInvoices
) {
    public record InvoiceDebtItem(
            Long invoiceId,
            String invoiceNumber,
            LocalDate billingPeriod,
            LocalDate dueDate,
            BigDecimal totalAmount,
            BigDecimal confirmedPaidAmount,
            BigDecimal remainingAmount,
            InvoiceStatus status,
            boolean overdue
    ) {
    }
}
