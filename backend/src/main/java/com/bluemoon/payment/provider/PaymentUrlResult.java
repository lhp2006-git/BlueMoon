package com.bluemoon.payment.provider;

import java.time.Instant;

public record PaymentUrlResult(
        String paymentUrl,
        String providerReference,
        Instant expiresAt
) {
}
