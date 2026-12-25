package com.bluemoon.payment.provider;

import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.payment.entity.PaymentOrder;
import com.bluemoon.payment.entity.PaymentProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class VnpaySandboxPaymentProviderTest {

    private VnpaySandboxPaymentProvider provider;

    @BeforeEach
    void setUp() {
        VnpaySandboxProperties props = new VnpaySandboxProperties(
                "BLUEMOON_TEST",
                "TEST_SECRET_KEY_1234567890",
                "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html",
                "http://localhost:8080/api/payments/return/vnpay",
                15
        );
        provider = new VnpaySandboxPaymentProvider(props, new ObjectMapper());
    }

    @Test
    void createPaymentUrl_generatesSignedSandboxUrl() {
        PaymentOrder order = mock(PaymentOrder.class);
        when(order.getOrderCode()).thenReturn("BM-20261217-001");
        when(order.getAmount()).thenReturn(new BigDecimal("500000.00"));

        PaymentUrlResult result = provider.createPaymentUrl(order, "127.0.0.1", null);

        assertThat(result.paymentUrl()).startsWith("https://sandbox.vnpayment.vn/paymentv2/vpcpay.html?");
        assertThat(result.paymentUrl()).contains("vnp_Amount=50000000");
        assertThat(result.paymentUrl()).contains("vnp_TxnRef=BM-20261217-001");
        assertThat(result.paymentUrl()).contains("vnp_SecureHash=");
        assertThat(result.expiresAt()).isNotNull();
    }

    @Test
    void verifyAndParseWebhook_validSignature_succeedsAndSanitizesSensitiveFields() {
        Map<String, String> payload = new HashMap<>();
        payload.put("vnp_TxnRef", "BM-20261217-001");
        payload.put("vnp_TransactionNo", "145000123");
        payload.put("vnp_Amount", "50000000");
        payload.put("vnp_ResponseCode", "00");
        payload.put("vnp_TransactionStatus", "00");
        payload.put("cardNumber", "9704198526191432198");
        payload.put("cvv", "123");
        payload.put("vnp_SecureHash", provider.signParams(payload));

        VerifiedWebhookPayload verified = provider.verifyAndParseWebhook(payload);

        assertThat(verified.provider()).isEqualTo(PaymentProvider.VNPAY);
        assertThat(verified.succeeded()).isTrue();
        assertThat(verified.orderCode()).isEqualTo("BM-20261217-001");
        assertThat(verified.providerTransactionId()).isEqualTo("145000123");
        assertThat(verified.amount()).isEqualByComparingTo("500000.00");
        assertThat(verified.sanitizedPayloadJson())
                .doesNotContain("vnp_SecureHash")
                .doesNotContain("cardNumber")
                .doesNotContain("9704198526191432198")
                .doesNotContain("cvv");
    }

    @Test
    void verifyAndParseWebhook_invalidOrMissingSignature_throwsBadRequest() {
        Map<String, String> tampered = new HashMap<>();
        tampered.put("vnp_TxnRef", "BM-20261217-001");
        tampered.put("vnp_TransactionNo", "145000123");
        tampered.put("vnp_Amount", "50000000");
        tampered.put("vnp_ResponseCode", "00");
        tampered.put("vnp_SecureHash", "invalid-signature-hex");

        assertThatThrownBy(() -> provider.verifyAndParseWebhook(tampered))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid payment provider signature");

        tampered.remove("vnp_SecureHash");
        assertThatThrownBy(() -> provider.verifyAndParseWebhook(tampered))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Missing payment provider signature");
    }

    @Test
    void verifyAndParseWebhook_failedGatewayResponse_setsSucceededFalse() {
        Map<String, String> failed = new HashMap<>();
        failed.put("vnp_TxnRef", "BM-20261217-002");
        failed.put("vnp_TransactionNo", "145000999");
        failed.put("vnp_Amount", "50000000");
        failed.put("vnp_ResponseCode", "24");
        failed.put("vnp_TransactionStatus", "02");
        failed.put("vnp_SecureHash", provider.signParams(failed));

        VerifiedWebhookPayload verified = provider.verifyAndParseWebhook(failed);

        assertThat(verified.succeeded()).isFalse();
        assertThat(verified.responseCode()).isEqualTo("24");
        assertThat(verified.eventType()).isEqualTo("PAYMENT_FAILED");
    }
}
