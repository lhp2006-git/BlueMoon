package com.bluemoon.apartment.controller;

import com.bluemoon.apartment.dto.ApartmentResidentResponse;
import com.bluemoon.apartment.dto.CreateApartmentResidentRequest;
import com.bluemoon.apartment.dto.MoveOutResidentRequest;
import com.bluemoon.apartment.dto.UpdateApartmentResidentRequest;
import com.bluemoon.apartment.entity.RelationType;
import com.bluemoon.apartment.entity.ResidencyStatus;
import com.bluemoon.apartment.service.ApartmentResidentService;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Set;

@RestController
@RequestMapping("/api/apartments/{apartmentId}/residents")
public class ApartmentResidentController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "apartmentResidentId", "moveInDate", "moveOutDate", "relationType", "residentStatus", "createdAt"
    );

    private final ApartmentResidentService apartmentResidentService;

    public ApartmentResidentController(ApartmentResidentService apartmentResidentService) {
        this.apartmentResidentService = apartmentResidentService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT', 'RESIDENT')")
    public ApiResponse<PageResponse<ApartmentResidentResponse>> listApartmentResidents(
            @PathVariable Long apartmentId,
            @RequestParam(required = false) ResidencyStatus status,
            @RequestParam(required = false) RelationType relationType,
            Authentication authentication,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction
    ) {
        Pageable pageable = PaginationUtils.of(page, size, sortBy, direction, ALLOWED_SORT_FIELDS, "moveInDate");
        return ApiResponse.ok(apartmentResidentService.listApartmentResidents(
                apartmentId, status, relationType, authentication.getName(), pageable
        ));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<ApartmentResidentResponse> addApartmentResident(
            @PathVariable Long apartmentId,
            @Valid @RequestBody CreateApartmentResidentRequest request,
            Authentication authentication
    ) {
        return ApiResponse.ok(
                "Apartment resident recorded",
                apartmentResidentService.addApartmentResident(apartmentId, request, authentication.getName())
        );
    }

    @PutMapping("/{apartmentResidentId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<ApartmentResidentResponse> updateApartmentResident(
            @PathVariable Long apartmentId,
            @PathVariable Long apartmentResidentId,
            @Valid @RequestBody UpdateApartmentResidentRequest request,
            Authentication authentication
    ) {
        return ApiResponse.ok(
                "Apartment resident updated",
                apartmentResidentService.updateApartmentResident(
                        apartmentId, apartmentResidentId, request, authentication.getName()
                )
        );
    }

    @PatchMapping("/{apartmentResidentId}/move-out")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<ApartmentResidentResponse> moveOutResident(
            @PathVariable Long apartmentId,
            @PathVariable Long apartmentResidentId,
            @Valid @RequestBody MoveOutResidentRequest request,
            Authentication authentication
    ) {
        return ApiResponse.ok(
                "Resident move-out recorded",
                apartmentResidentService.moveOutResident(
                        apartmentId, apartmentResidentId, request, authentication.getName()
                )
        );
    }
}
