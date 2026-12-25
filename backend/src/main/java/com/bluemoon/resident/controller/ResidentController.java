package com.bluemoon.resident.controller;

import com.bluemoon.apartment.dto.ApartmentResidentResponse;
import com.bluemoon.apartment.dto.OwnershipResponse;
import com.bluemoon.common.api.ApiResponse;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.api.PaginationUtils;
import com.bluemoon.resident.dto.CreateResidentRequest;
import com.bluemoon.resident.dto.LinkResidentUserRequest;
import com.bluemoon.resident.dto.ResidentResponse;
import com.bluemoon.resident.dto.UpdateResidentRequest;
import com.bluemoon.resident.entity.ResidentStatus;
import com.bluemoon.resident.service.ResidentService;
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
@RequestMapping("/api/residents")
public class ResidentController {

    private static final Set<String> RESIDENT_SORT_FIELDS = Set.of(
            "residentId", "fullName", "phone", "email", "status", "createdAt"
    );
    private static final Set<String> OWNERSHIP_SORT_FIELDS = Set.of(
            "ownershipId", "validFrom", "validTo", "ownershipShare", "createdAt"
    );
    private static final Set<String> RESIDENCY_SORT_FIELDS = Set.of(
            "apartmentResidentId", "moveInDate", "moveOutDate", "relationType", "residentStatus", "createdAt"
    );

    private final ResidentService residentService;

    public ResidentController(ResidentService residentService) {
        this.residentService = residentService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public ApiResponse<PageResponse<ResidentResponse>> listResidents(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) ResidentStatus status,
            @RequestParam(required = false) Boolean linkedToUser,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction, Authentication authentication
    ) {
        Pageable pageable = PaginationUtils.of(page, size, sortBy, direction, RESIDENT_SORT_FIELDS, "fullName");
        return ApiResponse.ok(residentService.listResidents(keyword, status, linkedToUser, pageable, authentication.getName()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<ResidentResponse> createResident(@Valid @RequestBody CreateResidentRequest request, Authentication authentication) {
        return ApiResponse.ok("Resident created", residentService.createResident(request, authentication.getName()));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ApiResponse<ResidentResponse> getResident(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.ok(residentService.getResident(id, authentication.getName()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<ResidentResponse> updateResident(
            @PathVariable Long id,
            @Valid @RequestBody UpdateResidentRequest request, Authentication authentication
    ) {
        return ApiResponse.ok("Resident updated", residentService.updateResident(id, request, authentication.getName()));
    }

    @PutMapping("/{id}/user")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<ResidentResponse> linkUser(
            @PathVariable Long id,
            @RequestBody LinkResidentUserRequest request, Authentication authentication
    ) {
        return ApiResponse.ok("Resident user link updated", residentService.linkUser(id, request, authentication.getName()));
    }

    @GetMapping("/{id}/ownerships")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ApiResponse<PageResponse<OwnershipResponse>> listResidentOwnerships(
            @PathVariable Long id,
            Authentication authentication,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction
    ) {
        Pageable pageable = PaginationUtils.of(page, size, sortBy, direction, OWNERSHIP_SORT_FIELDS, "validFrom");
        return ApiResponse.ok(residentService.listResidentOwnershipHistory(id, authentication.getName(), pageable));
    }

    @GetMapping("/{id}/residencies")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ApiResponse<PageResponse<ApartmentResidentResponse>> listResidentResidencies(
            @PathVariable Long id,
            Authentication authentication,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction
    ) {
        Pageable pageable = PaginationUtils.of(page, size, sortBy, direction, RESIDENCY_SORT_FIELDS, "moveInDate");
        return ApiResponse.ok(residentService.listResidentResidencyHistory(id, authentication.getName(), pageable));
    }
}
