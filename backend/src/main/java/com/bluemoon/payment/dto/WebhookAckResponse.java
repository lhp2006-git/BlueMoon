package com.bluemoon.payment.dto;

import com.bluemoon.payment.entity.PaymentProvider;
import com.bluemoon.payment.entity.WebhookProcessingStatus;

public record WebhookAckResponse(
        PaymentProvider provider,
        String providerEventId,
        String orderCode,
        WebhookProcessingStatus processingStatus,
        boolean duplicate,
        String message
) {
}
