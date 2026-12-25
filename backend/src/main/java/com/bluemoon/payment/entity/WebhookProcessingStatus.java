package com.bluemoon.payment.entity;

public enum WebhookProcessingStatus {
    RECEIVED,
    PROCESSED,
    DUPLICATE,
    IGNORED,
    FAILED
}
