package com.bluemoon.parking.controller;

import com.bluemoon.common.api.ApiResponse;
import com.bluemoon.parking.dto.CreateVehicleRequest;
import com.bluemoon.parking.dto.UpdateVehicleRequest;
import com.bluemoon.parking.dto.VehicleResponse;
import com.bluemoon.parking.entity.VehicleStatus;
import com.bluemoon.parking.service.VehicleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/vehicles")
public class VehicleController {

    private final VehicleService vehicleService;

    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<VehicleResponse>> registerVehicle(
            @Valid @RequestBody CreateVehicleRequest request,
            Authentication authentication
    ) {
        boolean isStaff = hasStaffRole(authentication);
        VehicleResponse response = vehicleService.registerVehicle(request, authentication.getName(), isStaff);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Vehicle registered successfully", response));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<List<VehicleResponse>>> listAllVehicles(
            @RequestParam(required = false) VehicleStatus status, Authentication authentication
    ) {
        return ResponseEntity.ok(ApiResponse.ok(vehicleService.listAllVehicles(status, authentication.getName())));
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<VehicleResponse>>> listMyVehicles(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok(vehicleService.listMyVehicles(authentication.getName())));
    }

    @PutMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<VehicleResponse>> updateVehicle(
            @PathVariable Long id,
            @Valid @RequestBody UpdateVehicleRequest request,
            Authentication authentication
    ) {
        boolean isStaff = hasStaffRole(authentication);
        VehicleResponse response = vehicleService.updateVehicle(id, request, authentication.getName(), isStaff);
        return ResponseEntity.ok(ApiResponse.ok("Vehicle updated successfully", response));
    }

    private boolean hasStaffRole(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_MANAGER"));
    }
}
