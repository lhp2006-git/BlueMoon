package com.bluemoon.payment.dto;

import com.bluemoon.payment.entity.PaymentProvider;
import com.bluemoon.payment.entity.TransactionStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PaymentTransactionResponse(
        Long transactionId,
        Long paymentOrderId,
        String providerTransactionId,
        PaymentProvider provider,
        BigDecimal amount,
        TransactionStatus transactionStatus,
        Instant transactionTime,
        String responseCode,
        String responseMessage
) {
}
