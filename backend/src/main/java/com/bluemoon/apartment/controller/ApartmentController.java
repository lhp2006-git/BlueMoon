package com.bluemoon.apartment.controller;

import com.bluemoon.apartment.dto.ApartmentResponse;
import com.bluemoon.apartment.dto.CreateBuildingApartmentRequest;
import com.bluemoon.apartment.dto.UpdateApartmentRequest;
import com.bluemoon.apartment.dto.UpdateApartmentStatusRequest;
import com.bluemoon.apartment.entity.ApartmentStatus;
import com.bluemoon.apartment.service.ApartmentService;
import com.bluemoon.common.api.ApiResponse;
import com.bluemoon.common.api.PageResponse;
import com.bluemoon.common.api.PaginationUtils;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@RestController
public class ApartmentController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "apartmentId", "apartmentCode", "floorNumber", "areaM2", "bedroomCount", "status", "createdAt"
    );

    private final ApartmentService apartmentService;

    public ApartmentController(ApartmentService apartmentService) {
        this.apartmentService = apartmentService;
    }

    @GetMapping("/api/apartments")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public ApiResponse<PageResponse<ApartmentResponse>> listApartments(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) String apartmentCode,
            @RequestParam(required = false) Integer floorNumber,
            @RequestParam(required = false) ApartmentStatus status,
            Authentication authentication,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction
    ) {
        Pageable pageable = PaginationUtils.of(page, size, sortBy, direction, ALLOWED_SORT_FIELDS, "apartmentCode");
        return ApiResponse.ok(apartmentService.listApartments(
                buildingId, apartmentCode, floorNumber, status, authentication.getName(), pageable
        ));
    }

    @GetMapping("/api/buildings/{buildingId}/apartments")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public ApiResponse<PageResponse<ApartmentResponse>> listApartmentsByBuilding(
            @PathVariable Long buildingId,
            @RequestParam(required = false) String apartmentCode,
            @RequestParam(required = false) Integer floorNumber,
            @RequestParam(required = false) ApartmentStatus status,
            Authentication authentication,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction
    ) {
        Pageable pageable = PaginationUtils.of(page, size, sortBy, direction, ALLOWED_SORT_FIELDS, "apartmentCode");
        return ApiResponse.ok(apartmentService.listApartmentsByBuilding(
                buildingId, apartmentCode, floorNumber, status, authentication.getName(), pageable
        ));
    }

    @PostMapping("/api/buildings/{buildingId}/apartments")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<ApartmentResponse> createApartment(
            @PathVariable Long buildingId,
            @Valid @RequestBody CreateBuildingApartmentRequest request,
            Authentication authentication
    ) {
        return ApiResponse.ok(
                "Apartment created",
                apartmentService.createApartment(buildingId, request, authentication.getName())
        );
    }

    @GetMapping("/api/apartments/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ApiResponse<ApartmentResponse> getApartment(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.ok(apartmentService.getApartment(id, authentication.getName()));
    }

    @PutMapping("/api/apartments/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<ApartmentResponse> updateApartment(
            @PathVariable Long id,
            @Valid @RequestBody UpdateApartmentRequest request,
            Authentication authentication
    ) {
        return ApiResponse.ok(
                "Apartment updated",
                apartmentService.updateApartment(id, request, authentication.getName())
        );
    }

    @PatchMapping("/api/apartments/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<ApartmentResponse> updateApartmentStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateApartmentStatusRequest request,
            Authentication authentication
    ) {
        return ApiResponse.ok(
                "Apartment status updated",
                apartmentService.updateApartmentStatus(id, request, authentication.getName())
        );
    }
}
