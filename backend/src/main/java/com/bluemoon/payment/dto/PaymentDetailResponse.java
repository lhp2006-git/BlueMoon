package com.bluemoon.payment.dto;

import java.util.List;

public record PaymentDetailResponse(
        PaymentOrderResponse order,
        List<PaymentTransactionResponse> transactions
) {
}
