package com.bluemoon.payment.provider;

import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.payment.entity.PaymentOrder;
import com.bluemoon.payment.entity.PaymentProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Map;

/**
 * Mock sandbox payment provider for VIETQR (development & testing without real money).
 * Demonstrates swappable PaymentProviderAdapter architecture alongside VNPAY.
 */
@Component
public class MockVietQrSandboxProvider implements PaymentProviderAdapter {

    private static final String HMAC_SHA256 = "HmacSHA256";

    private final String webhookSecret;
    private final ObjectMapper objectMapper;

    public MockVietQrSandboxProvider(
            @Value("${app.payment.vietqr.webhook-secret}") String webhookSecret,
            ObjectMapper objectMapper
    ) {
        this.webhookSecret = webhookSecret;
        this.objectMapper = objectMapper;
    }

    @Override
    public PaymentProvider getProvider() {
        return PaymentProvider.VIETQR;
    }

    @Override
    public PaymentUrlResult createPaymentUrl(PaymentOrder order, String clientIp, String returnUrl) {
        Instant expiresAt = Instant.now().plus(15, ChronoUnit.MINUTES);
        String url = "https://sandbox.vietqr.local/pay?orderCode=" + order.getOrderCode()
                + "&amount=" + order.getAmount().setScale(2, RoundingMode.HALF_UP).toPlainString();
        return new PaymentUrlResult(url, order.getOrderCode(), expiresAt);
    }

    @Override
    public VerifiedWebhookPayload verifyAndParseWebhook(Map<String, String> payload) {
        if (payload == null || payload.isEmpty()) {
            throw new BadRequestException("Webhook payload must not be empty");
        }
        String signature = payload.get("signature");
        String eventId = payload.get("eventId");
        String orderCode = payload.get("orderCode");
        String providerTxId = payload.get("providerTransactionId");
        String amountStr = payload.get("amount");
        String status = payload.get("status");

        if (signature == null || signature.isBlank()
                || eventId == null || eventId.isBlank()
                || orderCode == null || orderCode.isBlank()
                || providerTxId == null || providerTxId.isBlank()
                || amountStr == null || amountStr.isBlank()
                || status == null || status.isBlank()) {
            throw new BadRequestException("Missing required VIETQR sandbox webhook fields");
        }

        String canonical = eventId.trim() + "|" + orderCode.trim() + "|" + providerTxId.trim()
                + "|" + amountStr.trim() + "|" + status.trim();
        String expected = sign(canonical);
        boolean valid = MessageDigest.isEqual(
                expected.toLowerCase().getBytes(StandardCharsets.UTF_8),
                signature.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
        if (!valid) {
            throw new BadRequestException("Invalid payment provider signature");
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(amountStr.trim()).setScale(2, RoundingMode.HALF_UP);
        } catch (NumberFormatException ex) {
            throw new BadRequestException("Invalid amount format");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Webhook amount must be positive");
        }

        boolean succeeded = "SUCCEEDED".equalsIgnoreCase(status.trim());
        String sanitizedJson = PaymentPayloadSanitizer.toSanitizedJson(payload, objectMapper);

        return new VerifiedWebhookPayload(
                PaymentProvider.VIETQR,
                eventId.trim(),
                orderCode.trim(),
                providerTxId.trim(),
                amount,
                succeeded,
                succeeded ? "00" : "99",
                succeeded ? "Confirmed by VIETQR sandbox" : "Failed in VIETQR sandbox",
                succeeded ? "PAYMENT_SUCCEEDED" : "PAYMENT_FAILED",
                sanitizedJson
        );
    }

    public String signPayload(String eventId, String orderCode, String providerTxId, String amount, String status) {
        return sign(eventId + "|" + orderCode + "|" + providerTxId + "|" + amount + "|" + status);
    }

    private String sign(String data) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Unable to compute HMAC-SHA256 signature", ex);
        }
    }
}
