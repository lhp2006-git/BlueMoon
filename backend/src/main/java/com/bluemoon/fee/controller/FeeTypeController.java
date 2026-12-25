package com.bluemoon.fee.controller;

import com.bluemoon.common.api.ApiResponse;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.api.PaginationUtils;
import com.bluemoon.fee.dto.CreateFeeTypeRequest;
import com.bluemoon.fee.dto.FeeTypeResponse;
import com.bluemoon.fee.dto.UpdateFeeTypeRequest;
import com.bluemoon.fee.entity.FeeCalculationMethod;
import com.bluemoon.fee.service.FeeTypeService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Set;

@RestController
@RequestMapping("/api/fee-types")
public class FeeTypeController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "feeTypeId", "feeName", "calculationMethod", "unitPrice", "effectiveFrom", "isActive", "createdAt"
    );

    private final FeeTypeService feeTypeService;

    public FeeTypeController(FeeTypeService feeTypeService) {
        this.feeTypeService = feeTypeService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ApiResponse<PageResponse<FeeTypeResponse>> listFeeTypes(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(defaultValue = "true") boolean includeGlobal,
            @RequestParam(required = false) FeeCalculationMethod calculationMethod,
            @RequestParam(required = false) Boolean isActive,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate effectiveDate,
            Authentication authentication,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction
    ) {
        Pageable pageable = PaginationUtils.of(page, size, sortBy, direction, ALLOWED_SORT_FIELDS, "feeName");
        return ApiResponse.ok(feeTypeService.listFeeTypes(
                buildingId, includeGlobal, calculationMethod, isActive, effectiveDate, authentication.getName(), pageable
        ));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public ApiResponse<FeeTypeResponse> createFeeType(
            @Valid @RequestBody CreateFeeTypeRequest request,
            Authentication authentication
    ) {
        return ApiResponse.ok("Fee type created", feeTypeService.createFeeType(request, authentication.getName()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public ApiResponse<FeeTypeResponse> updateFeeType(
            @PathVariable Long id,
            @Valid @RequestBody UpdateFeeTypeRequest request,
            Authentication authentication
    ) {
        return ApiResponse.ok("Fee type updated", feeTypeService.updateFeeType(id, request, authentication.getName()));
    }
}
