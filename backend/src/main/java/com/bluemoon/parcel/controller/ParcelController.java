package com.bluemoon.parcel.controller;

import com.bluemoon.common.api.*;
import com.bluemoon.parcel.dto.*;
import com.bluemoon.parcel.entity.ParcelStatus;
import com.bluemoon.parcel.service.ParcelService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.Set;

@RestController
@RequestMapping("/api/parcels")
public class ParcelController {
    private final ParcelService service;
    private static final String READ = "hasAnyRole('ADMIN','MANAGER','ACCOUNTANT','RESIDENT')";
    private static final String WRITE = "hasAnyRole('MANAGER','ACCOUNTANT')";

    public ParcelController(ParcelService service) { this.service = service; }

    @GetMapping
    @PreAuthorize(READ)
    public ApiResponse<PageResponse<ParcelResponse>> list(
            @RequestParam(required = false) Long apartmentId,
            @RequestParam(required = false) String apartmentCode,
            @RequestParam(required = false) String trackingCode,
            @RequestParam(required = false) ParcelStatus status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size, Authentication auth) {
        return ApiResponse.ok(service.list(apartmentId, apartmentCode, trackingCode, status, false, auth.getName(),
                PaginationUtils.of(page, size, null, null, Set.of("receivedAt"), "receivedAt")));
    }

    @GetMapping("/my-apartment")
    @PreAuthorize("hasRole('RESIDENT')")
    public ApiResponse<PageResponse<ParcelResponse>> mine(
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size, Authentication auth) {
        return ApiResponse.ok(service.list(null, null, null, null, true, auth.getName(),
                PaginationUtils.of(page, size, null, null, Set.of("receivedAt"), "receivedAt")));
    }

    @GetMapping("/{id}")
    @PreAuthorize(READ)
    public ApiResponse<ParcelResponse> get(@PathVariable Long id, Authentication auth) {
        return ApiResponse.ok(service.get(id, auth.getName()));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize(WRITE)
    public ApiResponse<ParcelResponse> create(@Valid @RequestBody CreateParcelRequest request, Authentication auth) {
        return ApiResponse.ok("Parcel received", service.create(request, auth.getName()));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize(WRITE)
    public ApiResponse<ParcelResponse> status(@PathVariable Long id,
            @Valid @RequestBody ChangeParcelStatusRequest request, Authentication auth) {
        return ApiResponse.ok(service.changeStatus(id, request, auth.getName()));
    }

    @PostMapping("/{id}/handover")
    @PreAuthorize(WRITE)
    public ApiResponse<ParcelResponse> handover(@PathVariable Long id, Authentication auth) {
        return ApiResponse.ok(service.handover(id, auth.getName()));
    }
}
