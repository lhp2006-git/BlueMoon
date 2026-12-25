package com.bluemoon.parking.service;

import com.bluemoon.building.entity.Building;
import com.bluemoon.building.repository.BuildingRepository;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.common.exception.ResourceNotFoundException;
import com.bluemoon.parking.dto.CreateParkingAssignmentRequest;
import com.bluemoon.parking.dto.CreateParkingSlotRequest;
import com.bluemoon.parking.dto.ParkingAssignmentResponse;
import com.bluemoon.parking.dto.ParkingSlotResponse;
import com.bluemoon.parking.entity.ParkingAssignment;
import com.bluemoon.parking.entity.ParkingAssignmentStatus;
import com.bluemoon.parking.entity.ParkingSlot;
import com.bluemoon.parking.entity.ParkingSlotStatus;
import com.bluemoon.parking.entity.Vehicle;
import com.bluemoon.parking.entity.VehicleStatus;
import com.bluemoon.parking.repository.ParkingAssignmentRepository;
import com.bluemoon.parking.repository.ParkingSlotRepository;
import com.bluemoon.parking.repository.VehicleRepository;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.apartment.repository.ApartmentOwnershipRepository;
import com.bluemoon.apartment.repository.ApartmentResidentRepository;
import com.bluemoon.apartment.entity.ResidencyStatus;
import java.time.LocalDate;
import java.time.ZoneId;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class ParkingService {

    private final ParkingSlotRepository parkingSlotRepository;
    private final ParkingAssignmentRepository parkingAssignmentRepository;
    private final VehicleRepository vehicleRepository;
    private final BuildingRepository buildingRepository;
    private final ApartmentRepository apartmentRepository;
    private final UserRepository userRepository;
    private final AccessControlService access;
    private final ApartmentOwnershipRepository ownerships;
    private final ApartmentResidentRepository residents;

    public ParkingService(
            ParkingSlotRepository parkingSlotRepository,
            ParkingAssignmentRepository parkingAssignmentRepository,
            VehicleRepository vehicleRepository,
            BuildingRepository buildingRepository, ApartmentRepository apartmentRepository,
            UserRepository userRepository, AccessControlService access,
            ApartmentOwnershipRepository ownerships, ApartmentResidentRepository residents
    ) {
        this.parkingSlotRepository = parkingSlotRepository;
        this.parkingAssignmentRepository = parkingAssignmentRepository;
        this.vehicleRepository = vehicleRepository;
        this.buildingRepository = buildingRepository;
        this.apartmentRepository = apartmentRepository;
        this.userRepository = userRepository;
        this.access = access;
        this.ownerships = ownerships;
        this.residents = residents;
    }

    @Transactional
    public ParkingSlotResponse createSlot(CreateParkingSlotRequest request, String email) {
        access.requireBuildingManagerAccess(getUser(email).getUserId(), request.buildingId());
        Building building = buildingRepository.findById(request.buildingId())
                .orElseThrow(() -> new ResourceNotFoundException("Building not found: " + request.buildingId()));

        String normalizedCode = request.slotCode().trim().toUpperCase();
        if (parkingSlotRepository.existsByBuildingBuildingIdAndSlotCodeIgnoreCase(
                building.getBuildingId(), normalizedCode)) {
            throw new ConflictException("Parking slot code already exists in building: " + normalizedCode);
        }

        ParkingSlot slot = ParkingSlot.create(
                building,
                normalizedCode,
                request.floorOrZone().trim(),
                request.vehicleTypeSupported()
        );
        return toSlotResponse(parkingSlotRepository.save(slot));
    }

    @Transactional(readOnly = true)
    public List<ParkingSlotResponse> listSlots(Long buildingId, ParkingSlotStatus status, String email) {
        User actor = getUser(email);
        if (buildingId != null) access.requireBuildingVisibility(actor.getUserId(), buildingId);
        List<ParkingSlot> slots;
        if (buildingId != null && status != null) {
            slots = parkingSlotRepository.findByBuildingBuildingIdAndStatusOrderBySlotCodeAsc(buildingId, status);
        } else if (buildingId != null) {
            slots = parkingSlotRepository.findByBuildingBuildingIdOrderBySlotCodeAsc(buildingId);
        } else {
            slots = parkingSlotRepository.findAll();
        }
        List<Long> visibleBuildings = access.getAccessibleBuildingIds(actor.getUserId());
        if (!access.isStaff(actor.getUserId()) && !access.isAdmin(actor.getUserId())) {
            visibleBuildings = access.getAccessibleApartmentIdsForResident(actor.getUserId()).stream()
                    .map(id -> buildingIdForApartment(id)).filter(java.util.Objects::nonNull).distinct().toList();
        }
        final List<Long> buildingScope = visibleBuildings;
        return slots.stream().filter(s -> access.isAdmin(actor.getUserId()) || buildingScope.contains(s.getBuilding().getBuildingId()))
                .map(this::toSlotResponse).toList();
    }

    @Transactional
    public ParkingAssignmentResponse createAssignment(
            CreateParkingAssignmentRequest request,
            String approverEmail
    ) {
        if (request.validTo() != null && !request.validTo().isAfter(request.validFrom())) {
            throw new BadRequestException("validTo must be after validFrom");
        }

        Vehicle vehicle = vehicleRepository.findById(request.vehicleId())
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found: " + request.vehicleId()));
        ParkingSlot slot = parkingSlotRepository.findByIdForUpdate(request.parkingSlotId())
                .orElseThrow(() -> new ResourceNotFoundException("Parking slot not found: " + request.parkingSlotId()));
        User approver = userRepository.findByEmailIgnoreCase(approverEmail)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + approverEmail));
        if (slot.getStatus() == ParkingSlotStatus.MAINTENANCE || slot.getStatus() == ParkingSlotStatus.INACTIVE) {
            throw new BadRequestException("Parking slot is not available for assignment: " + slot.getStatus());
        }

        if (vehicle.getVehicleType() != slot.getVehicleTypeSupported()) {
            throw new BadRequestException(
                    "Vehicle type " + vehicle.getVehicleType()
                            + " is not supported by slot " + slot.getSlotCode()
                            + " (" + slot.getVehicleTypeSupported() + ")"
            );
        }

        Long buildingId = slot.getBuilding().getBuildingId();
        access.requireBuildingManagerAccess(approver.getUserId(), buildingId);
        if (!residentInBuilding(vehicle.getResident().getResidentId(), buildingId)) {
            throw new com.bluemoon.common.exception.ForbiddenException("Vehicle resident does not belong to this building");
        }

        if (parkingAssignmentRepository.hasOverlappingActiveAssignment(
                slot.getParkingSlotId(), request.validFrom(), request.validTo())) {
            throw new ConflictException("Parking slot already has an overlapping active assignment");
        }

        vehicle.setStatus(VehicleStatus.ACTIVE);
        Instant now = Instant.now();
        boolean currentlyActive = !request.validFrom().isAfter(now)
                && (request.validTo() == null || request.validTo().isAfter(now));
        slot.setStatus(currentlyActive ? ParkingSlotStatus.OCCUPIED : ParkingSlotStatus.AVAILABLE);

        ParkingAssignment assignment = ParkingAssignment.create(
                vehicle,
                slot,
                request.validFrom(),
                request.validTo(),
                approver
        );
        return toAssignmentResponse(parkingAssignmentRepository.save(assignment));
    }

    @Transactional(readOnly = true)
    public List<ParkingAssignmentResponse> listAssignments(ParkingAssignmentStatus status, String email) {
        User actor = getUser(email);
        List<ParkingAssignment> assignments = (status != null)
                ? parkingAssignmentRepository.findByStatusOrderByValidFromDesc(status)
                : parkingAssignmentRepository.findAll();
        return assignments.stream().filter(a -> canManage(actor.getUserId(), a.getParkingSlot().getBuilding().getBuildingId()))
                .map(this::toAssignmentResponse).toList();
    }

    @Transactional
    public ParkingAssignmentResponse endAssignment(Long assignmentId, String email) {
        ParkingAssignment assignment = parkingAssignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Parking assignment not found: " + assignmentId));

        if (assignment.getStatus() != ParkingAssignmentStatus.ACTIVE) {
            throw new BadRequestException("Only ACTIVE assignments can be ended");
        }
        ParkingSlot slot = parkingSlotRepository.findByIdForUpdate(assignment.getParkingSlot().getParkingSlotId())
                .orElseThrow(() -> new ResourceNotFoundException("Parking slot not found"));
        access.requireBuildingManagerAccess(getUser(email).getUserId(), slot.getBuilding().getBuildingId());
        Instant now = Instant.now();
        if (now.isAfter(assignment.getValidFrom())) assignment.end(now);
        else assignment.cancel();
        boolean reserved = parkingAssignmentRepository.findByParkingSlotParkingSlotIdOrderByValidFromDesc(slot.getParkingSlotId())
                .stream().anyMatch(a -> !a.getAssignmentId().equals(assignmentId)
                        && a.getStatus() == ParkingAssignmentStatus.ACTIVE
                        && (a.getValidTo() == null || a.getValidTo().isAfter(now)));
        slot.setStatus(reserved ? ParkingSlotStatus.OCCUPIED : ParkingSlotStatus.AVAILABLE);
        return toAssignmentResponse(parkingAssignmentRepository.save(assignment));
    }

    private User getUser(String email) {
        return userRepository.findByEmailIgnoreCase(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private boolean canManage(Long userId, Long buildingId) {
        try { access.requireBuildingManagerAccess(userId, buildingId); return true; }
        catch (com.bluemoon.common.exception.ForbiddenException ex) { return false; }
    }

    private boolean residentInBuilding(Long residentId, Long buildingId) {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        return ownerships.findByResidentResidentId(residentId).stream().anyMatch(o ->
                o.getApartment().getBuilding().getBuildingId().equals(buildingId)
                && !o.getValidFrom().isAfter(today) && (o.getValidTo() == null || !o.getValidTo().isBefore(today)))
                || residents.findByResidentResidentId(residentId).stream().anyMatch(r ->
                r.getApartment().getBuilding().getBuildingId().equals(buildingId)
                && r.getResidentStatus() == ResidencyStatus.ACTIVE && !r.getMoveInDate().isAfter(today)
                && (r.getMoveOutDate() == null || !r.getMoveOutDate().isBefore(today)));
    }

    private Long buildingIdForApartment(Long apartmentId) {
        return apartmentRepository.findById(apartmentId).map(a -> a.getBuilding().getBuildingId()).orElse(null);
    }

    private ParkingSlotResponse toSlotResponse(ParkingSlot slot) {
        return new ParkingSlotResponse(
                slot.getParkingSlotId(),
                slot.getBuilding().getBuildingId(),
                slot.getBuilding().getBuildingCode(),
                slot.getSlotCode(),
                slot.getFloorOrZone(),
                slot.getVehicleTypeSupported(),
                slot.getStatus(),
                slot.getCreatedAt()
        );
    }

    private ParkingAssignmentResponse toAssignmentResponse(ParkingAssignment assignment) {
        return new ParkingAssignmentResponse(
                assignment.getAssignmentId(),
                assignment.getVehicle().getVehicleId(),
                assignment.getVehicle().getLicensePlate(),
                assignment.getVehicle().getVehicleType(),
                assignment.getParkingSlot().getParkingSlotId(),
                assignment.getParkingSlot().getSlotCode(),
                assignment.getParkingSlot().getFloorOrZone(),
                assignment.getValidFrom(),
                assignment.getValidTo(),
                assignment.getStatus(),
                assignment.getApprovedByUser().getUserId(),
                assignment.getCreatedAt()
        );
    }
}
