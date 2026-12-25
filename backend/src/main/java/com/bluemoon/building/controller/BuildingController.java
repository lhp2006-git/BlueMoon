package com.bluemoon.building.controller;

import com.bluemoon.building.dto.AssignBuildingStaffRequest;
import com.bluemoon.building.dto.BuildingResponse;
import com.bluemoon.building.dto.BuildingStaffResponse;
import com.bluemoon.building.dto.BuildingStatisticsResponse;
import com.bluemoon.building.dto.CreateBuildingRequest;
import com.bluemoon.building.dto.UpdateBuildingRequest;
import com.bluemoon.building.entity.BuildingStatus;
import com.bluemoon.building.service.BuildingService;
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

import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/buildings")
public class BuildingController {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "buildingId", "buildingCode", "buildingName", "status", "createdAt"
    );

    private final BuildingService buildingService;

    public BuildingController(BuildingService buildingService) {
        this.buildingService = buildingService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public ApiResponse<PageResponse<BuildingResponse>> listBuildings(
            Authentication authentication,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) BuildingStatus status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size,
            @RequestParam(required = false) String sortBy,
            @RequestParam(required = false) String direction
    ) {
        Pageable pageable = PaginationUtils.of(page, size, sortBy, direction, ALLOWED_SORT_FIELDS, "buildingCode");
        return ApiResponse.ok(buildingService.listBuildings(keyword, status, authentication.getName(), pageable));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<BuildingResponse> createBuilding(@Valid @RequestBody CreateBuildingRequest request) {
        return ApiResponse.ok("Building created", buildingService.createBuilding(request));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public ApiResponse<BuildingResponse> getBuilding(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.ok(buildingService.getBuilding(id, authentication.getName()));
    }

    @GetMapping("/{id}/statistics")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public ApiResponse<BuildingStatisticsResponse> getBuildingStatistics(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ApiResponse.ok(buildingService.getBuildingStatistics(id, authentication.getName()));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ApiResponse<BuildingResponse> updateBuilding(
            @PathVariable Long id,
            @Valid @RequestBody UpdateBuildingRequest request,
            Authentication authentication
    ) {
        return ApiResponse.ok("Building updated", buildingService.updateBuilding(id, request, authentication.getName()));
    }

    @PostMapping("/{id}/staff")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<BuildingStaffResponse> assignStaff(
            @PathVariable Long id,
            @Valid @RequestBody AssignBuildingStaffRequest request
    ) {
        return ApiResponse.ok("Staff assigned to building", buildingService.assignStaff(id, request));
    }

    @GetMapping("/{id}/staff")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER', 'ACCOUNTANT')")
    public ApiResponse<List<BuildingStaffResponse>> listStaff(
            @PathVariable Long id,
            Authentication authentication
    ) {
        return ApiResponse.ok(buildingService.listStaff(id, authentication.getName()));
    }
}
