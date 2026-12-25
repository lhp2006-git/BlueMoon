package com.bluemoon.apartment.controller;

import com.bluemoon.apartment.dto.ContractResponse;
import com.bluemoon.apartment.dto.CreateContractRequest;
import com.bluemoon.apartment.dto.UpdateContractRequest;
import com.bluemoon.apartment.entity.ContractStatus;
import com.bluemoon.apartment.service.ContractService;
import com.bluemoon.common.api.ApiResponse;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.api.PaginationUtils;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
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

import java.util.Set;

@RestController
@RequestMapping("/api/contracts")
public class ContractController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "contractId", "contractNumber", "startDate", "endDate", "contractStatus", "createdAt"
    );

    private final ContractService contractService;

    public ContractController(ContractService contractService) {
        this.contractService = contractService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ApiResponse<PageResponse<ContractResponse>> listContracts(
            @RequestParam(required = false) Long apartmentId,
            @RequestParam(required = false) ContractStatus status,
            @RequestParam(required = false) Long residentId,
            Authentication authentication,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction
    ) {
        Pageable pageable = PaginationUtils.of(page, size, sortBy, direction, ALLOWED_SORT_FIELDS, "startDate");
        return ApiResponse.ok(contractService.listContracts(
                apartmentId, status, residentId, authentication.getName(), pageable
        ));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<ContractResponse> createContract(
            @Valid @RequestBody CreateContractRequest request,
            Authentication authentication
    ) {
        return ApiResponse.ok(
                "Contract created",
                contractService.createContract(request, authentication.getName())
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ApiResponse<ContractResponse> getContract(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.ok(contractService.getContract(id, authentication.getName()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<ContractResponse> updateContract(
            @PathVariable Long id,
            @Valid @RequestBody UpdateContractRequest request,
            Authentication authentication
    ) {
        return ApiResponse.ok(
                "Contract updated",
                contractService.updateContract(id, request, authentication.getName())
        );
    }
}
