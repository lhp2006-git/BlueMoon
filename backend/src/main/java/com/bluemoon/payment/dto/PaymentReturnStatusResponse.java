package com.bluemoon.payment.dto;

import com.bluemoon.payment.entity.PaymentOrderStatus;

public record PaymentReturnStatusResponse(
        String orderCode,
        PaymentOrderStatus paymentStatus,
        boolean confirmed,
        String message
) {
}
