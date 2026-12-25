package com.bluemoon.payment.controller;

import com.bluemoon.common.api.ApiResponse;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.api.PaginationUtils;
import com.bluemoon.payment.dto.PaymentDetailResponse;
import com.bluemoon.payment.service.PaymentService;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@RestController
@RequestMapping("/api/invoices/{invoiceId}/payments")
public class InvoicePaymentController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "paymentOrderId", "orderCode", "amount", "paymentMethod", "paymentStatus", "createdAt"
    );

    private final PaymentService paymentService;

    public InvoicePaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ApiResponse<PageResponse<PaymentDetailResponse>> listInvoicePayments(
            @PathVariable Long invoiceId,
            Authentication authentication,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction
    ) {
        Pageable pageable = PaginationUtils.of(page, size, sortBy, direction, ALLOWED_SORT_FIELDS, "createdAt");
        return ApiResponse.ok(paymentService.listInvoicePayments(invoiceId, authentication.getName(), pageable));
    }
}
