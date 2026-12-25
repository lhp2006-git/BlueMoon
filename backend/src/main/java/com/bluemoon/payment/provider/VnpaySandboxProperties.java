package com.bluemoon.payment.provider;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.payment.vnpay")
public record VnpaySandboxProperties(
        String tmnCode,
        String hashSecret,
        String payUrl,
        String defaultReturnUrl,
        int expireMinutes
) {
    public VnpaySandboxProperties {
        if (tmnCode == null || tmnCode.isBlank()) {
            tmnCode = "BLUEMOON_SANDBOX";
        }
        if (hashSecret == null || hashSecret.isBlank()) {
            throw new IllegalArgumentException("VNPAY hash secret must be configured");
        }
        if (payUrl == null || payUrl.isBlank()) {
            payUrl = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";
        }
        if (defaultReturnUrl == null || defaultReturnUrl.isBlank()) {
            defaultReturnUrl = "http://localhost:8080/api/payments/return/vnpay";
        }
        if (expireMinutes <= 0) {
            expireMinutes = 15;
        }
    }
}
