package com.bluemoon.payment.dto;

import com.bluemoon.payment.entity.PaymentMethod;
import com.bluemoon.payment.entity.PaymentOrderStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentOrderResponse(
        Long paymentOrderId,
        Long invoiceId,
        Long userId,
        String orderCode,
        BigDecimal amount,
        PaymentMethod paymentMethod,
        PaymentOrderStatus paymentStatus,
        String idempotencyKey,
        Instant createdAt,
        Instant updatedAt
) {
}
