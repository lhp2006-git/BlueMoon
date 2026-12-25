package com.bluemoon.payment.mapper;

import com.bluemoon.payment.dto.PaymentOrderResponse;
import com.bluemoon.payment.dto.PaymentTransactionResponse;
import com.bluemoon.payment.entity.PaymentOrder;
import com.bluemoon.payment.entity.PaymentTransaction;
import org.springframework.stereotype.Component;

@Component
public class PaymentMapper {

    public PaymentOrderResponse toOrderResponse(PaymentOrder entity) {
        return new PaymentOrderResponse(
                entity.getPaymentOrderId(),
                entity.getInvoice().getInvoiceId(),
                entity.getUser().getUserId(),
                entity.getOrderCode(),
                entity.getAmount(),
                entity.getPaymentMethod(),
                entity.getPaymentStatus(),
                entity.getIdempotencyKey(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public PaymentTransactionResponse toTransactionResponse(PaymentTransaction entity) {
        return new PaymentTransactionResponse(
                entity.getTransactionId(),
                entity.getPaymentOrder().getPaymentOrderId(),
                entity.getProviderTransactionId(),
                entity.getProvider(),
                entity.getAmount(),
                entity.getTransactionStatus(),
                entity.getTransactionTime(),
                entity.getResponseCode(),
                entity.getResponseMessage()
        );
    }
}
