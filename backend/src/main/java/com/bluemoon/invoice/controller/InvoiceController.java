package com.bluemoon.invoice.controller;

import com.bluemoon.common.api.ApiResponse;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.api.PaginationUtils;
import com.bluemoon.invoice.dto.AddInvoiceDetailRequest;
import com.bluemoon.invoice.dto.CreateInvoiceRequest;
import com.bluemoon.invoice.dto.InvoiceResponse;
import com.bluemoon.invoice.entity.InvoiceStatus;
import com.bluemoon.invoice.service.InvoiceService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Set;

@RestController
@RequestMapping("/api/invoices")
public class InvoiceController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "invoiceId", "invoiceNumber", "billingPeriod", "issueDate", "dueDate", "totalAmount", "invoiceStatus", "createdAt"
    );

    private final InvoiceService invoiceService;

    public InvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ApiResponse<PageResponse<InvoiceResponse>> listInvoices(
            @RequestParam(required = false) Long apartmentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate billingPeriod,
            @RequestParam(required = false) InvoiceStatus status,
            Authentication authentication,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction
    ) {
        Pageable pageable = PaginationUtils.of(page, size, sortBy, direction, ALLOWED_SORT_FIELDS, "billingPeriod");
        return ApiResponse.ok(invoiceService.listInvoices(
                apartmentId, billingPeriod, status, authentication.getName(), pageable
        ));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public ApiResponse<InvoiceResponse> createInvoice(
            @Valid @RequestBody CreateInvoiceRequest request,
            Authentication authentication
    ) {
        return ApiResponse.ok("Invoice created", invoiceService.createInvoice(request, authentication.getName()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ApiResponse<InvoiceResponse> getInvoice(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.ok(invoiceService.getInvoice(id, authentication.getName()));
    }

    @PostMapping("/{id}/details")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public ApiResponse<InvoiceResponse> addInvoiceDetail(
            @PathVariable Long id,
            @Valid @RequestBody AddInvoiceDetailRequest request,
            Authentication authentication
    ) {
        return ApiResponse.ok(
                "Invoice detail added",
                invoiceService.addInvoiceDetail(id, request, authentication.getName())
        );
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public ApiResponse<InvoiceResponse> cancelInvoice(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.ok("Invoice cancelled", invoiceService.cancelInvoice(id, authentication.getName()));
    }
}
