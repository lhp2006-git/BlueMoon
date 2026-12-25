package com.bluemoon.payment.dto;

import com.bluemoon.payment.entity.PaymentProvider;

import java.time.Instant;

public record PaymentInitiationResponse(
        PaymentOrderResponse order,
        PaymentProvider provider,
        String paymentUrl,
        Instant expiresAt,
        boolean sandboxMode
) {
}
