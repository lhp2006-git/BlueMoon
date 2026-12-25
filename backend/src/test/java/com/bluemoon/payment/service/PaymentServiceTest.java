package com.bluemoon.payment.service;

import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.fee.service.FeeCalculationEngine;
import com.bluemoon.invoice.entity.Invoice;
import com.bluemoon.invoice.entity.InvoiceStatus;
import com.bluemoon.invoice.repository.InvoiceRepository;
import com.bluemoon.payment.dto.CreatePaymentOrderRequest;
import com.bluemoon.payment.dto.PaymentInitiationResponse;
import com.bluemoon.payment.dto.PaymentReturnStatusResponse;
import com.bluemoon.payment.dto.WebhookAckResponse;
import com.bluemoon.payment.entity.PaymentMethod;
import com.bluemoon.payment.entity.PaymentOrder;
import com.bluemoon.payment.entity.PaymentOrderStatus;
import com.bluemoon.payment.entity.PaymentProvider;
import com.bluemoon.payment.entity.PaymentTransaction;
import com.bluemoon.payment.entity.PaymentWebhookEvent;
import com.bluemoon.payment.entity.TransactionStatus;
import com.bluemoon.payment.entity.WebhookProcessingStatus;
import com.bluemoon.payment.mapper.PaymentMapper;
import com.bluemoon.payment.provider.PaymentProviderRegistry;
import com.bluemoon.payment.provider.VnpaySandboxPaymentProvider;
import com.bluemoon.payment.provider.VnpaySandboxProperties;
import com.bluemoon.payment.repository.PaymentOrderRepository;
import com.bluemoon.payment.repository.PaymentTransactionRepository;
import com.bluemoon.payment.repository.PaymentWebhookEventRepository;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock private PaymentOrderRepository paymentOrderRepository;
    @Mock private PaymentTransactionRepository paymentTransactionRepository;
    @Mock private PaymentWebhookEventRepository webhookEventRepository;
    @Mock private InvoiceRepository invoiceRepository;
    @Mock private UserRepository userRepository;
    @Mock private AccessControlService accessControlService;

    @Mock private User residentUser;
    @Mock private Apartment apartment;

    private VnpaySandboxPaymentProvider vnpayProvider;
    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        VnpaySandboxProperties props = new VnpaySandboxProperties(
                "BLUEMOON_TEST",
                "TEST_SECRET_KEY_1234567890",
                "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html",
                "http://localhost:8080/api/payments/return/vnpay",
                15
        );
        vnpayProvider = new VnpaySandboxPaymentProvider(props, new ObjectMapper());
        PaymentProviderRegistry registry = new PaymentProviderRegistry(List.of(vnpayProvider));

        paymentService = new PaymentService(
                paymentOrderRepository,
                paymentTransactionRepository,
                webhookEventRepository,
                invoiceRepository,
                userRepository,
                accessControlService,
                registry,
                new FeeCalculationEngine(),
                new PaymentMapper()
        );
    }

    @Test
    void createPaymentOrder_rejectsAmountExceedingRemainingBalance() {
        when(userRepository.findByEmailIgnoreCase("resident@bluemoon.vn")).thenReturn(Optional.of(residentUser));
        when(residentUser.getUserId()).thenReturn(5L);
        when(apartment.getApartmentId()).thenReturn(100L);
        when(paymentOrderRepository.findByIdempotencyKey("idem-overpay")).thenReturn(Optional.empty());

        Invoice invoice = Invoice.create(
                apartment, "INV-1", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15), null
        );
        invoice.setTotalAmount(new BigDecimal("1000000.00"));
        invoice.setPaidAmount(new BigDecimal("400000.00"));
        invoice.setInvoiceStatus(InvoiceStatus.PARTIAL);
        when(invoiceRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(invoice));

        CreatePaymentOrderRequest request = new CreatePaymentOrderRequest(
                10L, new BigDecimal("700000.00"), PaymentMethod.VNPAY, "idem-overpay"
        );

        assertThatThrownBy(() -> paymentService.createPaymentOrder(request, "resident@bluemoon.vn", "127.0.0.1", null))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("exceeds remaining");
    }

    @Test
    void createPaymentOrder_validPartialAmount_createsOrderAndSandboxUrl() {
        when(userRepository.findByEmailIgnoreCase("resident@bluemoon.vn")).thenReturn(Optional.of(residentUser));
        when(residentUser.getUserId()).thenReturn(5L);
        when(apartment.getApartmentId()).thenReturn(100L);
        when(paymentOrderRepository.findByIdempotencyKey("idem-partial-1")).thenReturn(Optional.empty());

        Invoice invoice = Invoice.create(
                apartment, "INV-1", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15), null
        );
        invoice.setTotalAmount(new BigDecimal("1000000.00"));
        when(invoiceRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(invoice));
        when(paymentOrderRepository.save(any(PaymentOrder.class))).thenAnswer(inv -> inv.getArgument(0));
        when(paymentTransactionRepository.save(any(PaymentTransaction.class))).thenAnswer(inv -> inv.getArgument(0));

        CreatePaymentOrderRequest request = new CreatePaymentOrderRequest(
                10L, new BigDecimal("400000.00"), PaymentMethod.VNPAY, "idem-partial-1"
        );

        PaymentInitiationResponse response = paymentService.createPaymentOrder(
                request, "resident@bluemoon.vn", "127.0.0.1", null
        );

        assertThat(response.sandboxMode()).isTrue();
        assertThat(response.provider()).isEqualTo(PaymentProvider.VNPAY);
        assertThat(response.order().amount()).isEqualByComparingTo("400000.00");
        assertThat(response.order().paymentStatus()).isEqualTo(PaymentOrderStatus.PENDING);
        assertThat(response.paymentUrl()).contains("vnp_SecureHash=");
    }

    @Test
    void handleWebhook_partialThenRemainingPayment_transitionsInvoicePartialThenPaid() {
        Invoice invoice = Invoice.create(
                apartment, "INV-202612", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15), null
        );
        invoice.setTotalAmount(new BigDecimal("1000000.00"));

        // --- First partial payment: 400,000 ---
        PaymentOrder order1 = PaymentOrder.create(
                invoice, residentUser, "BM-PARTIAL-1", new BigDecimal("400000.00"), PaymentMethod.VNPAY, "idem-1"
        );
        PaymentTransaction tx1 = PaymentTransaction.createPending(order1, PaymentProvider.VNPAY, new BigDecimal("400000.00"));

        when(webhookEventRepository.findByProviderAndProviderEventId(PaymentProvider.VNPAY, "BM-PARTIAL-1:VNP1:00"))
                .thenReturn(Optional.empty());
        when(webhookEventRepository.save(any(PaymentWebhookEvent.class))).thenAnswer(inv -> inv.getArgument(0));
        when(paymentOrderRepository.findByOrderCodeForUpdate("BM-PARTIAL-1")).thenReturn(Optional.of(order1));
        when(paymentTransactionRepository.findByProviderAndProviderTransactionId(PaymentProvider.VNPAY, "VNP1"))
                .thenReturn(Optional.empty());
        when(invoiceRepository.findByIdForUpdate(any())).thenReturn(Optional.of(invoice));
        when(paymentTransactionRepository.findByPaymentOrderPaymentOrderId(any())).thenReturn(List.of(tx1));

        Map<String, String> webhook1 = signedVnpayWebhook("BM-PARTIAL-1", "VNP1", "40000000", "00");
        WebhookAckResponse ack1 = paymentService.handleWebhook("vnpay", webhook1);

        assertThat(ack1.duplicate()).isFalse();
        assertThat(ack1.processingStatus()).isEqualTo(WebhookProcessingStatus.PROCESSED);
        assertThat(tx1.getTransactionStatus()).isEqualTo(TransactionStatus.SUCCEEDED);
        assertThat(order1.getPaymentStatus()).isEqualTo(PaymentOrderStatus.SUCCEEDED);
        assertThat(invoice.getPaidAmount()).isEqualByComparingTo("400000.00");
        assertThat(invoice.getInvoiceStatus()).isEqualTo(InvoiceStatus.PARTIAL);

        // --- Second payment for remaining 600,000 ---
        PaymentOrder order2 = PaymentOrder.create(
                invoice, residentUser, "BM-PARTIAL-2", new BigDecimal("600000.00"), PaymentMethod.VNPAY, "idem-2"
        );
        PaymentTransaction tx2 = PaymentTransaction.createPending(order2, PaymentProvider.VNPAY, new BigDecimal("600000.00"));

        when(webhookEventRepository.findByProviderAndProviderEventId(PaymentProvider.VNPAY, "BM-PARTIAL-2:VNP2:00"))
                .thenReturn(Optional.empty());
        when(paymentOrderRepository.findByOrderCodeForUpdate("BM-PARTIAL-2")).thenReturn(Optional.of(order2));
        when(paymentTransactionRepository.findByProviderAndProviderTransactionId(PaymentProvider.VNPAY, "VNP2"))
                .thenReturn(Optional.empty());
        when(paymentTransactionRepository.findByPaymentOrderPaymentOrderId(any())).thenReturn(List.of(tx2));

        Map<String, String> webhook2 = signedVnpayWebhook("BM-PARTIAL-2", "VNP2", "60000000", "00");
        WebhookAckResponse ack2 = paymentService.handleWebhook("vnpay", webhook2);

        assertThat(ack2.processingStatus()).isEqualTo(WebhookProcessingStatus.PROCESSED);
        assertThat(invoice.getPaidAmount()).isEqualByComparingTo("1000000.00");
        assertThat(invoice.getInvoiceStatus()).isEqualTo(InvoiceStatus.PAID);
    }

    @Test
    void handleWebhook_failedGatewayResponse_marksFailedAndLeavesInvoiceUnchanged() {
        Invoice invoice = Invoice.create(
                apartment, "INV-FAIL", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15), null
        );
        invoice.setTotalAmount(new BigDecimal("500000.00"));
        PaymentOrder order = PaymentOrder.create(
                invoice, residentUser, "BM-FAIL-1", new BigDecimal("500000.00"), PaymentMethod.VNPAY, "idem-fail"
        );
        PaymentTransaction tx = PaymentTransaction.createPending(order, PaymentProvider.VNPAY, new BigDecimal("500000.00"));

        when(webhookEventRepository.findByProviderAndProviderEventId(PaymentProvider.VNPAY, "BM-FAIL-1:VNPFAIL:24"))
                .thenReturn(Optional.empty());
        when(webhookEventRepository.save(any(PaymentWebhookEvent.class))).thenAnswer(inv -> inv.getArgument(0));
        when(paymentOrderRepository.findByOrderCodeForUpdate("BM-FAIL-1")).thenReturn(Optional.of(order));
        when(paymentTransactionRepository.findByProviderAndProviderTransactionId(PaymentProvider.VNPAY, "VNPFAIL"))
                .thenReturn(Optional.empty());
        when(invoiceRepository.findByIdForUpdate(any())).thenReturn(Optional.of(invoice));
        when(paymentTransactionRepository.findByPaymentOrderPaymentOrderId(any())).thenReturn(List.of(tx));

        Map<String, String> failedWebhook = signedVnpayWebhook("BM-FAIL-1", "VNPFAIL", "50000000", "24");
        WebhookAckResponse ack = paymentService.handleWebhook("vnpay", failedWebhook);

        assertThat(ack.processingStatus()).isEqualTo(WebhookProcessingStatus.PROCESSED);
        assertThat(tx.getTransactionStatus()).isEqualTo(TransactionStatus.FAILED);
        assertThat(order.getPaymentStatus()).isEqualTo(PaymentOrderStatus.FAILED);
        assertThat(invoice.getPaidAmount()).isEqualByComparingTo("0.00");
        assertThat(invoice.getInvoiceStatus()).isEqualTo(InvoiceStatus.ISSUED);
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    void handleWebhook_duplicateEvent_isIdempotentAndDoesNotDoubleCount() {
        PaymentWebhookEvent alreadyProcessed = mock(PaymentWebhookEvent.class);
        when(webhookEventRepository.findByProviderAndProviderEventId(PaymentProvider.VNPAY, "BM-DUP-1:VNPDUP:00"))
                .thenReturn(Optional.of(alreadyProcessed));

        Map<String, String> dupWebhook = signedVnpayWebhook("BM-DUP-1", "VNPDUP", "50000000", "00");
        WebhookAckResponse ack = paymentService.handleWebhook("vnpay", dupWebhook);

        assertThat(ack.duplicate()).isTrue();
        assertThat(ack.processingStatus()).isEqualTo(WebhookProcessingStatus.DUPLICATE);
        verify(paymentOrderRepository, never()).findByOrderCodeForUpdate(any());
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    void handleWebhook_invalidSignature_throwsBadRequestWithoutMutatingState() {
        Map<String, String> badWebhook = new HashMap<>();
        badWebhook.put("vnp_TxnRef", "BM-BAD-SIG");
        badWebhook.put("vnp_TransactionNo", "VNP999");
        badWebhook.put("vnp_Amount", "50000000");
        badWebhook.put("vnp_ResponseCode", "00");
        badWebhook.put("vnp_SecureHash", "0000deadbeef");

        assertThatThrownBy(() -> paymentService.handleWebhook("vnpay", badWebhook))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid payment provider signature");

        verify(webhookEventRepository, never()).save(any());
        verify(invoiceRepository, never()).save(any());
    }

    @Test
    void handleWebhook_amountMismatch_throwsBadRequest() {
        Invoice invoice = Invoice.create(
                apartment, "INV-AMT", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15), null
        );
        invoice.setTotalAmount(new BigDecimal("500000.00"));
        PaymentOrder order = PaymentOrder.create(
                invoice, residentUser, "BM-AMT-1", new BigDecimal("500000.00"), PaymentMethod.VNPAY, "idem-amt"
        );

        when(webhookEventRepository.findByProviderAndProviderEventId(PaymentProvider.VNPAY, "BM-AMT-1:VNPAMT:00"))
                .thenReturn(Optional.empty());
        when(webhookEventRepository.save(any(PaymentWebhookEvent.class))).thenAnswer(inv -> inv.getArgument(0));
        when(paymentOrderRepository.findByOrderCodeForUpdate("BM-AMT-1")).thenReturn(Optional.of(order));

        // Signed webhook claims 400,000 instead of 500,000
        Map<String, String> mismatchWebhook = signedVnpayWebhook("BM-AMT-1", "VNPAMT", "40000000", "00");

        assertThatThrownBy(() -> paymentService.handleWebhook("vnpay", mismatchWebhook))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("does not match");
    }

    @Test
    void inspectReturnStatus_neverConfirmsPendingOrder() {
        Invoice invoice = mock(Invoice.class);
        PaymentOrder pendingOrder = PaymentOrder.create(
                invoice, residentUser, "BM-PENDING-1", new BigDecimal("500000.00"), PaymentMethod.VNPAY, "idem-p"
        );
        when(paymentOrderRepository.findByOrderCode("BM-PENDING-1")).thenReturn(Optional.of(pendingOrder));

        PaymentReturnStatusResponse status = paymentService.inspectReturnStatus("BM-PENDING-1");

        assertThat(status.confirmed()).isFalse();
        assertThat(status.paymentStatus()).isEqualTo(PaymentOrderStatus.PENDING);
        verify(paymentOrderRepository, never()).save(any());
    }

    private Map<String, String> signedVnpayWebhook(
            String orderCode,
            String providerTxId,
            String amountMinor,
            String responseCode
    ) {
        Map<String, String> payload = new HashMap<>();
        payload.put("vnp_TxnRef", orderCode);
        payload.put("vnp_TransactionNo", providerTxId);
        payload.put("vnp_Amount", amountMinor);
        payload.put("vnp_ResponseCode", responseCode);
        payload.put("vnp_TransactionStatus", responseCode);
        payload.put("vnp_SecureHash", vnpayProvider.signParams(payload));
        return payload;
    }
}
