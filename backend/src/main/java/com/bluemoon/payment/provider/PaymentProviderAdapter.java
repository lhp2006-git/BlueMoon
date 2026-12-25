package com.bluemoon.payment.provider;

import com.bluemoon.payment.entity.PaymentOrder;
import com.bluemoon.payment.entity.PaymentProvider;

import java.util.Map;

/**
 * Abstraction over external payment gateways (VNPAY, MoMo, VietQR, etc.)
 * allowing providers to be swapped without changing core payment business logic.
 */
public interface PaymentProviderAdapter {

    PaymentProvider getProvider();

    PaymentUrlResult createPaymentUrl(PaymentOrder order, String clientIp, String returnUrl);

    VerifiedWebhookPayload verifyAndParseWebhook(Map<String, String> payload);
}
