package com.bluemoon.invoice.controller;

import com.bluemoon.common.api.ApiResponse;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.api.PaginationUtils;
import com.bluemoon.invoice.dto.ApartmentDebtResponse;
import com.bluemoon.invoice.dto.InvoiceResponse;
import com.bluemoon.invoice.entity.InvoiceStatus;
import com.bluemoon.invoice.service.InvoiceService;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Set;

@RestController
@RequestMapping("/api/apartments/{apartmentId}")
public class ApartmentInvoiceController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "invoiceId", "invoiceNumber", "billingPeriod", "issueDate", "dueDate", "totalAmount", "invoiceStatus", "createdAt"
    );

    private final InvoiceService invoiceService;

    public ApartmentInvoiceController(InvoiceService invoiceService) {
        this.invoiceService = invoiceService;
    }

    @GetMapping("/invoices")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ApiResponse<PageResponse<InvoiceResponse>> listApartmentInvoices(
            @PathVariable Long apartmentId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate billingPeriod,
            @RequestParam(required = false) InvoiceStatus status,
            Authentication authentication,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction
    ) {
        Pageable pageable = PaginationUtils.of(page, size, sortBy, direction, ALLOWED_SORT_FIELDS, "billingPeriod");
        return ApiResponse.ok(invoiceService.listApartmentInvoices(
                apartmentId, billingPeriod, status, authentication.getName(), pageable
        ));
    }

    @GetMapping("/debt")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ApiResponse<ApartmentDebtResponse> getApartmentDebt(
            @PathVariable Long apartmentId,
            Authentication authentication
    ) {
        return ApiResponse.ok(invoiceService.getApartmentDebt(apartmentId, authentication.getName()));
    }
}
