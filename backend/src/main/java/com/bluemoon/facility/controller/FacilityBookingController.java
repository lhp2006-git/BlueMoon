package com.bluemoon.facility.controller;

import com.bluemoon.common.api.ApiResponse;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.api.PaginationUtils;
import com.bluemoon.facility.dto.CreateFacilityBookingRequest;
import com.bluemoon.facility.dto.FacilityBookingResponse;
import com.bluemoon.facility.entity.BookingStatus;
import com.bluemoon.facility.service.FacilityBookingService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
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

import java.util.Set;

@RestController
@RequestMapping("/api/facility-bookings")
public class FacilityBookingController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "bookingId", "startTime", "endTime", "status", "createdAt"
    );

    private final FacilityBookingService facilityBookingService;

    public FacilityBookingController(FacilityBookingService facilityBookingService) {
        this.facilityBookingService = facilityBookingService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<FacilityBookingResponse> createBooking(
            Authentication authentication,
            @Valid @RequestBody CreateFacilityBookingRequest request
    ) {
        return ApiResponse.ok(facilityBookingService.createBooking(authentication.getName(), request));
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<PageResponse<FacilityBookingResponse>> listMyBookings(
            Authentication authentication,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction
    ) {
        Pageable pageable = PaginationUtils.of(page, size, sortBy, direction, ALLOWED_SORT_FIELDS, "startTime");
        return ApiResponse.ok(facilityBookingService.listMyBookings(authentication.getName(), pageable));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<PageResponse<FacilityBookingResponse>> listBookings(
            Authentication authentication,
            @RequestParam(required = false) Long facilityId,
            @RequestParam(required = false) BookingStatus status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction
    ) {
        Pageable pageable = PaginationUtils.of(page, size, sortBy, direction, ALLOWED_SORT_FIELDS, "startTime");
        return ApiResponse.ok(facilityBookingService.listBookings(authentication.getName(), facilityId, status, pageable));
    }

    @PatchMapping("/{id}/cancel")
    @PreAuthorize("isAuthenticated()")
    public ApiResponse<FacilityBookingResponse> cancelBooking(
            Authentication authentication,
            @PathVariable Long id
    ) {
        return ApiResponse.ok(facilityBookingService.cancelBooking(authentication.getName(), id));
    }

    @PatchMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<FacilityBookingResponse> approveBooking(
            Authentication authentication,
            @PathVariable Long id
    ) {
        return ApiResponse.ok(facilityBookingService.approveBooking(authentication.getName(), id));
    }

    @PatchMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<FacilityBookingResponse> rejectBooking(
            Authentication authentication,
            @PathVariable Long id
    ) {
        return ApiResponse.ok(facilityBookingService.rejectBooking(authentication.getName(), id));
    }
}
