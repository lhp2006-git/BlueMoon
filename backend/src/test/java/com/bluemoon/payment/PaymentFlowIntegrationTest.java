package com.bluemoon.payment;

import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.common.exception.GlobalExceptionHandler;
import com.bluemoon.config.SecurityConfig;
import com.bluemoon.fee.service.FeeCalculationEngine;
import com.bluemoon.invoice.entity.Invoice;
import com.bluemoon.invoice.repository.InvoiceRepository;
import com.bluemoon.payment.controller.InvoicePaymentController;
import com.bluemoon.payment.controller.PaymentController;
import com.bluemoon.payment.entity.PaymentMethod;
import com.bluemoon.payment.entity.PaymentOrder;
import com.bluemoon.payment.entity.PaymentProvider;
import com.bluemoon.payment.entity.PaymentTransaction;
import com.bluemoon.payment.entity.PaymentWebhookEvent;
import com.bluemoon.payment.mapper.PaymentMapper;
import com.bluemoon.payment.provider.MockVietQrSandboxProvider;
import com.bluemoon.payment.provider.PaymentProviderRegistry;
import com.bluemoon.payment.provider.VnpaySandboxPaymentProvider;
import com.bluemoon.payment.provider.VnpaySandboxProperties;
import com.bluemoon.payment.repository.PaymentOrderRepository;
import com.bluemoon.payment.repository.PaymentTransactionRepository;
import com.bluemoon.payment.repository.PaymentWebhookEventRepository;
import com.bluemoon.payment.service.PaymentService;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.security.JwtAuthenticationFilter;
import com.bluemoon.security.JwtTokenProvider;
import com.bluemoon.security.TokenBlacklistService;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {PaymentController.class, InvoicePaymentController.class})
@Import({
        SecurityConfig.class,
        JwtAuthenticationFilter.class,
        GlobalExceptionHandler.class,
        FeeCalculationEngine.class,
        PaymentMapper.class,
        VnpaySandboxPaymentProvider.class,
        MockVietQrSandboxProvider.class,
        PaymentProviderRegistry.class,
        PaymentService.class
})
@EnableConfigurationProperties(VnpaySandboxProperties.class)
@ActiveProfiles("test")
class PaymentFlowIntegrationTest {


    @Autowired private MockMvc mockMvc;
    @Autowired private VnpaySandboxPaymentProvider vnpayProvider;
    @Autowired private ObjectMapper objectMapper;

    @MockitoBean private PaymentOrderRepository paymentOrderRepository;
    @MockitoBean private PaymentTransactionRepository paymentTransactionRepository;
    @MockitoBean private PaymentWebhookEventRepository webhookEventRepository;
    @MockitoBean private InvoiceRepository invoiceRepository;
    @MockitoBean private UserRepository userRepository;
    @MockitoBean private com.bluemoon.user.repository.UserRoleRepository userRoleRepository;
    @MockitoBean private AccessControlService accessControlService;
    @MockitoBean private JwtTokenProvider jwtTokenProvider;
    @MockitoBean private TokenBlacklistService tokenBlacklistService;

    @Test
    void unauthenticatedCreatePayment_returns401() throws Exception {
        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceId\":10,\"requestedAmount\":500000,\"paymentMethod\":\"VNPAY\",\"idempotencyKey\":\"k1\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    @WithMockUser(username = "resident@bluemoon.vn", roles = {"RESIDENT"})
    void createPayment_asResident_returnsSandboxUrl() throws Exception {
        User user = mock(User.class);
        when(user.getUserId()).thenReturn(5L);
        when(userRepository.findByEmailIgnoreCase("resident@bluemoon.vn")).thenReturn(Optional.of(user));

        Apartment apartment = mock(Apartment.class);
        when(apartment.getApartmentId()).thenReturn(100L);

        Invoice invoice = Invoice.create(
                apartment, "INV-202612", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15), null
        );
        invoice.setTotalAmount(new BigDecimal("1000000.00"));

        when(paymentOrderRepository.findByIdempotencyKey("idem-web-1")).thenReturn(Optional.empty());
        when(invoiceRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(invoice));
        when(paymentOrderRepository.save(any(PaymentOrder.class))).thenAnswer(inv -> inv.getArgument(0));
        when(paymentTransactionRepository.save(any(PaymentTransaction.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(post("/api/payments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"invoiceId\":10,\"requestedAmount\":400000.00,\"paymentMethod\":\"VNPAY\",\"idempotencyKey\":\"idem-web-1\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.sandboxMode").value(true))
                .andExpect(jsonPath("$.data.order.amount").value(400000.00))
                .andExpect(jsonPath("$.data.paymentUrl").isNotEmpty());
    }

    @Test
    void webhookEndpoint_acceptsValidSignedVnpayWebhookWithoutJwt_andRejectsInvalidSignature() throws Exception {
        Apartment apartment = mock(Apartment.class);
        Invoice invoice = Invoice.create(
                apartment, "INV-WEB", LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 15), null
        );
        invoice.setTotalAmount(new BigDecimal("500000.00"));

        User user = mock(User.class);
        PaymentOrder order = PaymentOrder.create(
                invoice, user, "BM-WEBHOOK-1", new BigDecimal("500000.00"), PaymentMethod.VNPAY, "idem-wh"
        );
        PaymentTransaction tx = PaymentTransaction.createPending(order, PaymentProvider.VNPAY, new BigDecimal("500000.00"));

        when(webhookEventRepository.findByProviderAndProviderEventId(PaymentProvider.VNPAY, "BM-WEBHOOK-1:TX100:00"))
                .thenReturn(Optional.empty());
        when(webhookEventRepository.save(any(PaymentWebhookEvent.class))).thenAnswer(inv -> inv.getArgument(0));
        when(paymentOrderRepository.findByOrderCodeForUpdate("BM-WEBHOOK-1")).thenReturn(Optional.of(order));
        when(paymentTransactionRepository.findByProviderAndProviderTransactionId(PaymentProvider.VNPAY, "TX100"))
                .thenReturn(Optional.empty());
        when(invoiceRepository.findByIdForUpdate(any())).thenReturn(Optional.of(invoice));
        when(paymentTransactionRepository.findByPaymentOrderPaymentOrderId(any())).thenReturn(List.of(tx));

        Map<String, String> validPayload = new HashMap<>();
        validPayload.put("vnp_TxnRef", "BM-WEBHOOK-1");
        validPayload.put("vnp_TransactionNo", "TX100");
        validPayload.put("vnp_Amount", "50000000");
        validPayload.put("vnp_ResponseCode", "00");
        validPayload.put("vnp_TransactionStatus", "00");
        validPayload.put("vnp_SecureHash", vnpayProvider.signParams(validPayload));

        mockMvc.perform(post("/api/payments/webhook/vnpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validPayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.processingStatus").value("PROCESSED"))
                .andExpect(jsonPath("$.data.duplicate").value(false));

        // Invalid signature must return 400
        validPayload.put("vnp_SecureHash", "tampered-signature");
        mockMvc.perform(post("/api/payments/webhook/vnpay")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validPayload)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"));
    }

    @Test
    void returnRedirectEndpoint_isReadOnlyAndDoesNotConfirmPendingPayment() throws Exception {
        Invoice invoice = mock(Invoice.class);
        User user = mock(User.class);
        PaymentOrder pending = PaymentOrder.create(
                invoice, user, "BM-RET-1", new BigDecimal("300000.00"), PaymentMethod.VNPAY, "idem-ret"
        );
        when(paymentOrderRepository.findByOrderCode("BM-RET-1")).thenReturn(Optional.of(pending));

        mockMvc.perform(get("/api/payments/return/vnpay").param("vnp_TxnRef", "BM-RET-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.orderCode").value("BM-RET-1"))
                .andExpect(jsonPath("$.data.paymentStatus").value("PENDING"))
                .andExpect(jsonPath("$.data.confirmed").value(false));
    }
}
