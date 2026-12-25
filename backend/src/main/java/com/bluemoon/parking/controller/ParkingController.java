package com.bluemoon.parking.controller;

import com.bluemoon.common.api.ApiResponse;
import com.bluemoon.parking.dto.CreateParkingAssignmentRequest;
import com.bluemoon.parking.dto.CreateParkingSlotRequest;
import com.bluemoon.parking.dto.ParkingAssignmentResponse;
import com.bluemoon.parking.dto.ParkingSlotResponse;
import com.bluemoon.parking.entity.ParkingAssignmentStatus;
import com.bluemoon.parking.entity.ParkingSlotStatus;
import com.bluemoon.parking.service.ParkingService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class ParkingController {

    private final ParkingService parkingService;

    public ParkingController(ParkingService parkingService) {
        this.parkingService = parkingService;
    }

    @GetMapping("/parking-slots")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<ParkingSlotResponse>>> listSlots(
            @RequestParam(required = false) Long buildingId,
            @RequestParam(required = false) ParkingSlotStatus status, Authentication authentication
    ) {
        return ResponseEntity.ok(ApiResponse.ok(parkingService.listSlots(buildingId, status, authentication.getName())));
    }

    @PostMapping("/parking-slots")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<ParkingSlotResponse>> createSlot(
            @Valid @RequestBody CreateParkingSlotRequest request, Authentication authentication
    ) {
        ParkingSlotResponse response = parkingService.createSlot(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Parking slot created successfully", response));
    }

    @PostMapping("/parking-assignments")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<ParkingAssignmentResponse>> createAssignment(
            @Valid @RequestBody CreateParkingAssignmentRequest request,
            Authentication authentication
    ) {
        ParkingAssignmentResponse response = parkingService.createAssignment(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Parking assignment created successfully", response));
    }

    @GetMapping("/parking-assignments")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<List<ParkingAssignmentResponse>>> listAssignments(
            @RequestParam(required = false) ParkingAssignmentStatus status, Authentication authentication
    ) {
        return ResponseEntity.ok(ApiResponse.ok(parkingService.listAssignments(status, authentication.getName())));
    }

    @PatchMapping("/parking-assignments/{id}/end")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<ParkingAssignmentResponse>> endAssignment(@PathVariable Long id, Authentication authentication) {
        ParkingAssignmentResponse response = parkingService.endAssignment(id, authentication.getName());
        return ResponseEntity.ok(ApiResponse.ok("Parking assignment ended successfully", response));
    }
}
