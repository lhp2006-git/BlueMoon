package com.bluemoon.facility.controller;

import com.bluemoon.common.api.ApiResponse;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.api.PaginationUtils;
import com.bluemoon.facility.dto.CreateFacilityRequest;
import com.bluemoon.facility.dto.FacilityAvailabilitySlotResponse;
import com.bluemoon.facility.dto.FacilityResponse;
import com.bluemoon.facility.dto.UpdateFacilityRequest;
import com.bluemoon.facility.entity.FacilityStatus;
import com.bluemoon.facility.service.FacilityService;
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

import java.time.Instant;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/facilities")
public class FacilityController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "facilityId", "name", "capacity", "status", "createdAt"
    );

    private final FacilityService facilityService;

    public FacilityController(FacilityService facilityService) {
        this.facilityService = facilityService;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<FacilityResponse>> listFacilities(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) FacilityStatus status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction
    ) {
        Pageable pageable = PaginationUtils.of(page, size, sortBy, direction, ALLOWED_SORT_FIELDS, "name");
        return ApiResponse.ok(facilityService.listFacilities(buildingId, status, pageable));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<FacilityResponse> getFacility(@PathVariable Long id) {
        return ApiResponse.ok(facilityService.getFacility(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<FacilityResponse> createFacility(
            Authentication authentication,
            @Valid @RequestBody CreateFacilityRequest request
    ) {
        return ApiResponse.ok(facilityService.createFacility(authentication.getName(), request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<FacilityResponse> updateFacility(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody UpdateFacilityRequest request
    ) {
        return ApiResponse.ok(facilityService.updateFacility(authentication.getName(), id, request));
    }

    @GetMapping("/{id}/availability")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<List<FacilityAvailabilitySlotResponse>> getAvailability(
            @PathVariable Long id,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) Instant to
    ) {
        return ApiResponse.ok(facilityService.getAvailability(id, from, to));
    }
}
