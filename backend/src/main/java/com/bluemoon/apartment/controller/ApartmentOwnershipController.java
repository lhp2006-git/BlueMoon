package com.bluemoon.apartment.controller;

import com.bluemoon.apartment.dto.CreateApartmentOwnershipRequest;
import com.bluemoon.apartment.dto.OwnershipResponse;
import com.bluemoon.apartment.dto.UpdateApartmentOwnershipRequest;
import com.bluemoon.apartment.service.ApartmentOwnershipService;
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
@RequestMapping("/api/apartments/{apartmentId}/ownerships")
public class ApartmentOwnershipController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "ownershipId", "validFrom", "validTo", "ownershipShare", "createdAt"
    );

    private final ApartmentOwnershipService ownershipService;

    public ApartmentOwnershipController(ApartmentOwnershipService ownershipService) {
        this.ownershipService = ownershipService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ApiResponse<PageResponse<OwnershipResponse>> listOwnerships(
            @PathVariable Long apartmentId,
            @RequestParam(required = false) Boolean activeOnly,
            Authentication authentication,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction
    ) {
        Pageable pageable = PaginationUtils.of(page, size, sortBy, direction, ALLOWED_SORT_FIELDS, "validFrom");
        return ApiResponse.ok(ownershipService.listOwnerships(apartmentId, activeOnly, authentication.getName(), pageable));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<OwnershipResponse> createOwnership(
            @PathVariable Long apartmentId,
            @Valid @RequestBody CreateApartmentOwnershipRequest request,
            Authentication authentication
    ) {
        return ApiResponse.ok(
                "Ownership recorded",
                ownershipService.createOwnership(apartmentId, request, authentication.getName())
        );
    }

    @PutMapping("/{ownershipId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<OwnershipResponse> updateOwnership(
            @PathVariable Long apartmentId,
            @PathVariable Long ownershipId,
            @Valid @RequestBody UpdateApartmentOwnershipRequest request,
            Authentication authentication
    ) {
        return ApiResponse.ok(
                "Ownership updated",
                ownershipService.updateOwnership(apartmentId, ownershipId, request, authentication.getName())
        );
    }
}
