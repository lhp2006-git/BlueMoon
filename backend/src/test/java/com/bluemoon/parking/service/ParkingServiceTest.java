package com.bluemoon.parking.service;

import com.bluemoon.building.repository.BuildingRepository;
import com.bluemoon.building.entity.Building;
import com.bluemoon.apartment.entity.ApartmentOwnership;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.apartment.repository.ApartmentOwnershipRepository;
import com.bluemoon.apartment.repository.ApartmentResidentRepository;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.parking.dto.CreateParkingAssignmentRequest;
import com.bluemoon.parking.dto.ParkingAssignmentResponse;
import com.bluemoon.parking.entity.ParkingAssignment;
import com.bluemoon.parking.entity.ParkingSlot;
import com.bluemoon.parking.entity.ParkingSlotStatus;
import com.bluemoon.parking.entity.Vehicle;
import com.bluemoon.parking.entity.VehicleType;
import com.bluemoon.parking.repository.ParkingAssignmentRepository;
import com.bluemoon.parking.repository.ParkingSlotRepository;
import com.bluemoon.parking.repository.VehicleRepository;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ParkingServiceTest {

    @Mock
    private ParkingSlotRepository parkingSlotRepository;
    @Mock
    private ParkingAssignmentRepository parkingAssignmentRepository;
    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private BuildingRepository buildingRepository;
    @Mock
    private UserRepository userRepository;
    @Mock private AccessControlService access;
    @Mock private ApartmentOwnershipRepository ownerships;
    @Mock private ApartmentRepository apartments;
    @Mock private ApartmentResidentRepository residents;

    @InjectMocks
    private ParkingService parkingService;

    @Test
    void createAssignment_mismatchedVehicleType_throwsBadRequest() {
        Vehicle vehicle = mock(Vehicle.class);
        when(vehicle.getVehicleType()).thenReturn(VehicleType.CAR);
        ParkingSlot slot = mock(ParkingSlot.class);
        when(slot.getStatus()).thenReturn(ParkingSlotStatus.AVAILABLE);
        when(slot.getVehicleTypeSupported()).thenReturn(VehicleType.MOTORBIKE);
        User approver = mock(User.class);

        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(parkingSlotRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(slot));
        when(userRepository.findByEmailIgnoreCase("manager@bluemoon.local")).thenReturn(Optional.of(approver));

        CreateParkingAssignmentRequest req = new CreateParkingAssignmentRequest(1L, 2L, Instant.now(), null);
        assertThatThrownBy(() -> parkingService.createAssignment(req, "manager@bluemoon.local"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void createAssignment_overlappingSlot_throwsConflict() {
        Vehicle vehicle = mock(Vehicle.class);
        when(vehicle.getVehicleType()).thenReturn(VehicleType.CAR);
        ParkingSlot slot = mock(ParkingSlot.class);
        when(slot.getParkingSlotId()).thenReturn(2L);
        when(slot.getStatus()).thenReturn(ParkingSlotStatus.AVAILABLE);
        when(slot.getVehicleTypeSupported()).thenReturn(VehicleType.CAR);
        Building building = mock(Building.class);
        when(building.getBuildingId()).thenReturn(10L);
        when(slot.getBuilding()).thenReturn(building);
        com.bluemoon.resident.entity.Resident resident = mock(com.bluemoon.resident.entity.Resident.class);
        when(resident.getResidentId()).thenReturn(20L);
        when(vehicle.getResident()).thenReturn(resident);
        ApartmentOwnership ownership = mock(ApartmentOwnership.class);
        com.bluemoon.apartment.entity.Apartment apartment = mock(com.bluemoon.apartment.entity.Apartment.class);
        when(ownership.getApartment()).thenReturn(apartment);
        when(apartment.getBuilding()).thenReturn(building);
        when(ownership.getValidFrom()).thenReturn(java.time.LocalDate.of(2000, 1, 1));
        when(ownerships.findByResidentResidentId(20L)).thenReturn(java.util.List.of(ownership));
        User approver = mock(User.class);

        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(parkingSlotRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(slot));
        when(userRepository.findByEmailIgnoreCase("manager@bluemoon.local")).thenReturn(Optional.of(approver));
        when(parkingAssignmentRepository.hasOverlappingActiveAssignment(any(), any(), any())).thenReturn(true);

        CreateParkingAssignmentRequest req = new CreateParkingAssignmentRequest(1L, 2L, Instant.now(), null);
        assertThatThrownBy(() -> parkingService.createAssignment(req, "manager@bluemoon.local"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void createAssignment_valid_marksSlotOccupied() {
        Vehicle vehicle = mock(Vehicle.class);
        when(vehicle.getVehicleType()).thenReturn(VehicleType.CAR);
        when(vehicle.getVehicleId()).thenReturn(1L);
        when(vehicle.getLicensePlate()).thenReturn("30A-123.45");
        ParkingSlot slot = mock(ParkingSlot.class);
        when(slot.getParkingSlotId()).thenReturn(2L);
        when(slot.getStatus()).thenReturn(ParkingSlotStatus.AVAILABLE);
        when(slot.getVehicleTypeSupported()).thenReturn(VehicleType.CAR);
        Building building = mock(Building.class);
        when(building.getBuildingId()).thenReturn(10L);
        when(slot.getBuilding()).thenReturn(building);
        com.bluemoon.resident.entity.Resident resident = mock(com.bluemoon.resident.entity.Resident.class);
        when(resident.getResidentId()).thenReturn(20L);
        when(vehicle.getResident()).thenReturn(resident);
        ApartmentOwnership ownership = mock(ApartmentOwnership.class);
        com.bluemoon.apartment.entity.Apartment apartment = mock(com.bluemoon.apartment.entity.Apartment.class);
        when(ownership.getApartment()).thenReturn(apartment);
        when(apartment.getBuilding()).thenReturn(building);
        when(ownership.getValidFrom()).thenReturn(java.time.LocalDate.of(2000, 1, 1));
        when(ownerships.findByResidentResidentId(20L)).thenReturn(java.util.List.of(ownership));
        when(slot.getSlotCode()).thenReturn("B1-01");
        User approver = mock(User.class);
        when(approver.getUserId()).thenReturn(5L);

        when(vehicleRepository.findById(1L)).thenReturn(Optional.of(vehicle));
        when(parkingSlotRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(slot));
        when(userRepository.findByEmailIgnoreCase("manager@bluemoon.local")).thenReturn(Optional.of(approver));
        when(parkingAssignmentRepository.hasOverlappingActiveAssignment(any(), any(), any())).thenReturn(false);
        when(parkingAssignmentRepository.save(any(ParkingAssignment.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateParkingAssignmentRequest req = new CreateParkingAssignmentRequest(1L, 2L, Instant.now(), null);
        ParkingAssignmentResponse res = parkingService.createAssignment(req, "manager@bluemoon.local");

        assertThat(res.slotCode()).isEqualTo("B1-01");
        verify(slot).setStatus(ParkingSlotStatus.OCCUPIED);
    }
}
