package com.bluemoon.payment.controller;

import com.bluemoon.common.api.ApiResponse;
import com.bluemoon.payment.dto.CreatePaymentOrderRequest;
import com.bluemoon.payment.dto.PaymentDetailResponse;
import com.bluemoon.payment.dto.PaymentInitiationResponse;
import com.bluemoon.payment.dto.PaymentReturnStatusResponse;
import com.bluemoon.payment.dto.WebhookAckResponse;
import com.bluemoon.payment.service.PaymentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/payments")
public class PaymentController {

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ApiResponse<PaymentInitiationResponse> createPayment(
            @Valid @RequestBody CreatePaymentOrderRequest request,
            @RequestParam(required = false) String returnUrl,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        String clientIp = extractClientIp(httpRequest);
        return ApiResponse.ok(
                "Payment order created",
                paymentService.createPaymentOrder(request, authentication.getName(), clientIp, returnUrl)
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ApiResponse<PaymentDetailResponse> getPayment(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.ok(paymentService.getPaymentOrder(id, authentication.getName()));
    }

    /**
     * Server-to-server webhook/IPN endpoint verified cryptographically by the provider adapter.
     * Supports JSON body payloads as well as query-parameter callbacks (e.g. VNPAY IPN).
     */
    @PostMapping("/webhook/{provider}")
    public ApiResponse<WebhookAckResponse> handleWebhook(
            @PathVariable String provider,
            @RequestParam(required = false) Map<String, String> queryParams,
            @RequestBody(required = false) Map<String, String> bodyParams
    ) {
        Map<String, String> merged = new HashMap<>();
        if (queryParams != null) {
            merged.putAll(queryParams);
        }
        if (bodyParams != null) {
            merged.putAll(bodyParams);
        }
        WebhookAckResponse ack = paymentService.handleWebhook(provider, merged);
        return ApiResponse.ok(ack.message(), ack);
    }

    /**
     * Read-only browser return URL handler. Never confirms payment based on redirect parameters.
     */
    @GetMapping("/return/{provider}")
    public ApiResponse<PaymentReturnStatusResponse> handleReturnRedirect(
            @PathVariable String provider,
            @RequestParam(name = "vnp_TxnRef", required = false) String vnpTxnRef,
            @RequestParam(name = "orderCode", required = false) String orderCode
    ) {
        String effectiveOrderCode = (orderCode != null && !orderCode.isBlank()) ? orderCode : vnpTxnRef;
        return ApiResponse.ok(paymentService.inspectReturnStatus(effectiveOrderCode));
    }

    private String extractClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "127.0.0.1";
    }
}
