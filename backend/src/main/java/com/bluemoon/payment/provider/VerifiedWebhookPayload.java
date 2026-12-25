package com.bluemoon.payment.provider;

import com.bluemoon.payment.entity.PaymentProvider;

import java.math.BigDecimal;

public record VerifiedWebhookPayload(
        PaymentProvider provider,
        String providerEventId,
        String orderCode,
        String providerTransactionId,
        BigDecimal amount,
        boolean succeeded,
        String responseCode,
        String responseMessage,
        String eventType,
        String sanitizedPayloadJson
) {
}
