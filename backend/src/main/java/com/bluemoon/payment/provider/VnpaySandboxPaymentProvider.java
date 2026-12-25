package com.bluemoon.payment.provider;

import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.payment.entity.PaymentOrder;
import com.bluemoon.payment.entity.PaymentProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;

/**
 * VNPAY Sandbox adapter implementing HMAC-SHA512 signed payment URL generation
 * and constant-time HMAC-SHA512 webhook/IPN verification.
 * Uses sandbox environment only; never processes real funds or stores card data.
 */
@Component
public class VnpaySandboxPaymentProvider implements PaymentProviderAdapter {

    private static final String HMAC_SHA512 = "HmacSHA512";
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final ZoneId VN_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter VNP_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final VnpaySandboxProperties properties;
    private final ObjectMapper objectMapper;

    public VnpaySandboxPaymentProvider(VnpaySandboxProperties properties, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    @Override
    public PaymentProvider getProvider() {
        return PaymentProvider.VNPAY;
    }

    @Override
    public PaymentUrlResult createPaymentUrl(PaymentOrder order, String clientIp, String returnUrl) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(properties.expireMinutes(), ChronoUnit.MINUTES);

        String effectiveReturnUrl = (returnUrl == null || returnUrl.isBlank())
                ? properties.defaultReturnUrl()
                : returnUrl.trim();
        String effectiveIp = (clientIp == null || clientIp.isBlank()) ? "127.0.0.1" : clientIp.trim();
        long amountVnp = order.getAmount().multiply(HUNDRED).setScale(0, RoundingMode.HALF_UP).longValueExact();

        TreeMap<String, String> params = new TreeMap<>();
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", properties.tmnCode());
        params.put("vnp_Amount", String.valueOf(amountVnp));
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_TxnRef", order.getOrderCode());
        params.put("vnp_OrderInfo", "Thanh toan hoa don BlueMoon " + order.getOrderCode());
        params.put("vnp_OrderType", "billpayment");
        params.put("vnp_Locale", "vn");
        params.put("vnp_ReturnUrl", effectiveReturnUrl);
        params.put("vnp_IpAddr", effectiveIp);
        params.put("vnp_CreateDate", VNP_TIME_FORMAT.format(now.atZone(VN_ZONE)));
        params.put("vnp_ExpireDate", VNP_TIME_FORMAT.format(expiresAt.atZone(VN_ZONE)));

        String canonicalQuery = buildCanonicalQuery(params);
        String secureHash = sign(canonicalQuery);
        String paymentUrl = properties.payUrl() + "?" + canonicalQuery + "&vnp_SecureHash=" + secureHash;

        return new PaymentUrlResult(paymentUrl, order.getOrderCode(), expiresAt);
    }

    @Override
    public VerifiedWebhookPayload verifyAndParseWebhook(Map<String, String> payload) {
        if (payload == null || payload.isEmpty()) {
            throw new BadRequestException("Webhook payload must not be empty");
        }

        String receivedHash = payload.get("vnp_SecureHash");
        if (receivedHash == null || receivedHash.isBlank()) {
            throw new BadRequestException("Missing payment provider signature");
        }

        TreeMap<String, String> signableParams = new TreeMap<>();
        for (Map.Entry<String, String> entry : payload.entrySet()) {
            String key = entry.getKey();
            String value = entry.getValue();
            if (key == null || value == null || value.isBlank()) {
                continue;
            }
            if ("vnp_SecureHash".equals(key) || "vnp_SecureHashType".equals(key)) {
                continue;
            }
            signableParams.put(key, value);
        }

        String expectedHash = sign(buildCanonicalQuery(signableParams));
        boolean validSignature = MessageDigest.isEqual(
                expectedHash.toLowerCase().getBytes(StandardCharsets.UTF_8),
                receivedHash.trim().toLowerCase().getBytes(StandardCharsets.UTF_8)
        );
        if (!validSignature) {
            throw new BadRequestException("Invalid payment provider signature");
        }

        String orderCode = requireNonBlank(payload.get("vnp_TxnRef"), "vnp_TxnRef");
        String providerTxId = requireNonBlank(payload.get("vnp_TransactionNo"), "vnp_TransactionNo");
        String amountStr = requireNonBlank(payload.get("vnp_Amount"), "vnp_Amount");
        String responseCode = requireNonBlank(payload.get("vnp_ResponseCode"), "vnp_ResponseCode");
        String transactionStatus = payload.getOrDefault("vnp_TransactionStatus", responseCode);

        BigDecimal amount = parseVnpayAmount(amountStr);
        boolean succeeded = "00".equals(responseCode) && "00".equals(transactionStatus);

        String explicitEventId = payload.get("vnp_EventId");
        String providerEventId = (explicitEventId != null && !explicitEventId.isBlank())
                ? explicitEventId.trim()
                : orderCode + ":" + providerTxId + ":" + responseCode;

        String eventType = succeeded ? "PAYMENT_SUCCEEDED" : "PAYMENT_FAILED";
        String responseMessage = succeeded
                ? "Transaction confirmed by VNPAY sandbox"
                : "Transaction failed or cancelled (code=" + responseCode + ")";

        String sanitizedJson = PaymentPayloadSanitizer.toSanitizedJson(payload, objectMapper);

        return new VerifiedWebhookPayload(
                PaymentProvider.VNPAY,
                providerEventId,
                orderCode,
                providerTxId,
                amount,
                succeeded,
                responseCode,
                responseMessage,
                eventType,
                sanitizedJson
        );
    }

    public String signParams(Map<String, String> params) {
        TreeMap<String, String> sorted = new TreeMap<>();
        for (Map.Entry<String, String> entry : params.entrySet()) {
            if (entry.getKey() != null
                    && entry.getValue() != null
                    && !entry.getValue().isBlank()
                    && !"vnp_SecureHash".equals(entry.getKey())
                    && !"vnp_SecureHashType".equals(entry.getKey())) {
                sorted.put(entry.getKey(), entry.getValue());
            }
        }
        return sign(buildCanonicalQuery(sorted));
    }

    private String buildCanonicalQuery(TreeMap<String, String> sortedParams) {
        StringBuilder sb = new StringBuilder();
        boolean first = true;
        for (Map.Entry<String, String> entry : sortedParams.entrySet()) {
            if (!first) {
                sb.append('&');
            }
            sb.append(URLEncoder.encode(entry.getKey(), StandardCharsets.US_ASCII));
            sb.append('=');
            sb.append(URLEncoder.encode(entry.getValue(), StandardCharsets.US_ASCII));
            first = false;
        }
        return sb.toString();
    }

    private String sign(String data) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA512);
            SecretKeySpec keySpec = new SecretKeySpec(
                    properties.hashSecret().getBytes(StandardCharsets.UTF_8),
                    HMAC_SHA512
            );
            mac.init(keySpec);
            byte[] rawHmac = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(rawHmac);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Unable to compute HMAC-SHA512 signature", ex);
        }
    }

    private BigDecimal parseVnpayAmount(String amountStr) {
        try {
            BigDecimal minorUnits = new BigDecimal(amountStr.trim());
            if (minorUnits.compareTo(BigDecimal.ZERO) <= 0) {
                throw new BadRequestException("Webhook amount must be positive");
            }
            return minorUnits.divide(HUNDRED, 2, RoundingMode.HALF_UP);
        } catch (NumberFormatException ex) {
            throw new BadRequestException("Invalid vnp_Amount format");
        }
    }

    private String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new BadRequestException("Missing required webhook parameter: " + fieldName);
        }
        return value.trim();
    }
}
