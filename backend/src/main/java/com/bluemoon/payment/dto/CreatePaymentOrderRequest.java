package com.bluemoon.payment.dto;

import com.bluemoon.payment.entity.PaymentMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record CreatePaymentOrderRequest(
        @NotNull(message = "Invoice ID is required")
        Long invoiceId,

        @DecimalMin(value = "0.01", message = "Payment amount must be greater than 0")
        BigDecimal requestedAmount,

        @NotNull(message = "Payment method is required")
        PaymentMethod paymentMethod,

        @NotBlank(message = "Idempotency key must not be blank")
        @Size(max = 100, message = "Idempotency key must not exceed 100 characters")
        String idempotencyKey
) {
}
