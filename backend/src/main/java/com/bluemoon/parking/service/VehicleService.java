package com.bluemoon.parking.service;

import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.common.exception.ForbiddenException;
import com.bluemoon.common.exception.ResourceNotFoundException;
import com.bluemoon.parking.dto.CreateVehicleRequest;
import com.bluemoon.parking.dto.UpdateVehicleRequest;
import com.bluemoon.parking.dto.VehicleResponse;
import com.bluemoon.parking.entity.Vehicle;
import com.bluemoon.parking.entity.VehicleStatus;
import com.bluemoon.parking.repository.VehicleRepository;
import com.bluemoon.resident.entity.Resident;
import com.bluemoon.resident.repository.ResidentRepository;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import com.bluemoon.security.AccessControlService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final ResidentRepository residentRepository;
    private final UserRepository userRepository;
    private final AccessControlService access;

    public VehicleService(
            VehicleRepository vehicleRepository,
            ResidentRepository residentRepository,
            UserRepository userRepository, AccessControlService access
    ) {
        this.vehicleRepository = vehicleRepository;
        this.residentRepository = residentRepository;
        this.userRepository = userRepository;
        this.access = access;
    }

    @Transactional
    public VehicleResponse registerVehicle(CreateVehicleRequest request, String currentUserEmail, boolean isStaff) {
        Resident resident = resolveTargetResident(request.residentId(), currentUserEmail, isStaff);
        if (isStaff) {
            User actor = userRepository.findByEmailIgnoreCase(currentUserEmail).orElseThrow(() -> new ResourceNotFoundException("User not found"));
            if (!access.canAccessResident(actor.getUserId(), resident.getResidentId())) {
                throw new ForbiddenException("Resident is outside your assigned buildings");
            }
        }
        String normalizedPlate = normalizeLicensePlate(request.licensePlate());

        if (vehicleRepository.existsByLicensePlateIgnoreCase(normalizedPlate)) {
            throw new ConflictException("License plate already exists: " + normalizedPlate);
        }

        Vehicle vehicle = Vehicle.create(
                resident,
                request.vehicleType(),
                normalizedPlate,
                request.brandModel()
        );
        return toResponse(vehicleRepository.save(vehicle));
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> listAllVehicles(VehicleStatus status, String email) {
        User actor = userRepository.findByEmailIgnoreCase(email).orElseThrow(() -> new ResourceNotFoundException("User not found"));
        List<Vehicle> vehicles = (status != null)
                ? vehicleRepository.findByStatusOrderByCreatedAtDesc(status)
                : vehicleRepository.findAll();
        return vehicles.stream().filter(v -> access.canAccessResident(actor.getUserId(), v.getResident().getResidentId()))
                .map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<VehicleResponse> listMyVehicles(String currentUserEmail) {
        Resident resident = findResidentByUserEmail(currentUserEmail);
        return vehicleRepository.findByResidentResidentIdOrderByCreatedAtDesc(resident.getResidentId())
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public VehicleResponse updateVehicle(
            Long vehicleId,
            UpdateVehicleRequest request,
            String currentUserEmail,
            boolean isStaff
    ) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle not found: " + vehicleId));

        if (!isStaff) {
            Resident currentResident = findResidentByUserEmail(currentUserEmail);
            if (!vehicle.getResident().getResidentId().equals(currentResident.getResidentId())) {
                throw new ForbiddenException("You do not have permission to update this vehicle");
            }
        } else {
            User actor = userRepository.findByEmailIgnoreCase(currentUserEmail).orElseThrow(() -> new ResourceNotFoundException("User not found"));
            if (!access.canAccessResident(actor.getUserId(), vehicle.getResident().getResidentId())) {
                throw new ForbiddenException("Vehicle is outside your assigned buildings");
            }
        }

        String normalizedPlate = normalizeLicensePlate(request.licensePlate());
        if (!vehicle.getLicensePlate().equalsIgnoreCase(normalizedPlate)
                && vehicleRepository.existsByLicensePlateIgnoreCase(normalizedPlate)) {
            throw new ConflictException("License plate already exists: " + normalizedPlate);
        }

        vehicle.updateDetails(request.vehicleType(), normalizedPlate, request.brandModel());
        return toResponse(vehicleRepository.save(vehicle));
    }

    private Resident resolveTargetResident(Long requestedResidentId, String currentUserEmail, boolean isStaff) {
        if (isStaff && requestedResidentId != null) {
            return residentRepository.findById(requestedResidentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Resident not found: " + requestedResidentId));
        }
        Resident ownResident = findResidentByUserEmail(currentUserEmail);
        if (requestedResidentId != null && !ownResident.getResidentId().equals(requestedResidentId)) {
            throw new ForbiddenException("Residents can only register vehicles for their own profile");
        }
        return ownResident;
    }

    private Resident findResidentByUserEmail(String email) {
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
        return residentRepository.findByUserUserId(user.getUserId())
                .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found for user: " + email));
    }

    private String normalizeLicensePlate(String licensePlate) {
        return licensePlate.trim().toUpperCase().replaceAll("\\s+", "");
    }

    private VehicleResponse toResponse(Vehicle vehicle) {
        return new VehicleResponse(
                vehicle.getVehicleId(),
                vehicle.getResident().getResidentId(),
                vehicle.getResident().getFullName(),
                vehicle.getVehicleType(),
                vehicle.getLicensePlate(),
                vehicle.getBrandModel(),
                vehicle.getStatus(),
                vehicle.getCreatedAt(),
                vehicle.getUpdatedAt()
        );
    }
}
