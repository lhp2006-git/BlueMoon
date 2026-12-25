package com.bluemoon.invoice.dto;

import com.bluemoon.fee.entity.FeeCalculationMethod;

import java.math.BigDecimal;

public record InvoiceDetailResponse(
        Long invoiceDetailId,
        Long feeTypeId,
        String feeNameSnapshot,
        FeeCalculationMethod calculationMethodSnapshot,
        BigDecimal quantity,
        BigDecimal unitPrice,
        BigDecimal amount,
        String description
) {
}
