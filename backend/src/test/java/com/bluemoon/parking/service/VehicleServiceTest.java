package com.bluemoon.parking.service;

import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.common.exception.ForbiddenException;
import com.bluemoon.parking.dto.CreateVehicleRequest;
import com.bluemoon.parking.dto.VehicleResponse;
import com.bluemoon.parking.entity.Vehicle;
import com.bluemoon.parking.entity.VehicleType;
import com.bluemoon.parking.repository.VehicleRepository;
import com.bluemoon.resident.entity.Resident;
import com.bluemoon.resident.repository.ResidentRepository;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class VehicleServiceTest {

    @Mock
    private VehicleRepository vehicleRepository;
    @Mock
    private ResidentRepository residentRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private VehicleService vehicleService;

    @Test
    void registerVehicle_normalizesLicensePlate_andSaves() {
        User user = mock(User.class);
        when(user.getUserId()).thenReturn(1L);
        Resident resident = mock(Resident.class);
        when(resident.getResidentId()).thenReturn(10L);
        when(resident.getFullName()).thenReturn("Nguyen Van A");

        when(userRepository.findByEmailIgnoreCase("resident@bluemoon.vn")).thenReturn(Optional.of(user));
        when(residentRepository.findByUserUserId(1L)).thenReturn(Optional.of(resident));
        when(vehicleRepository.existsByLicensePlateIgnoreCase("30A-123.45")).thenReturn(false);
        when(vehicleRepository.save(any(Vehicle.class))).thenAnswer(inv -> inv.getArgument(0));

        CreateVehicleRequest req = new CreateVehicleRequest(null, VehicleType.CAR, " 30a-123.45 ", "Toyota Vios");
        VehicleResponse res = vehicleService.registerVehicle(req, "resident@bluemoon.vn", false);

        assertThat(res.licensePlate()).isEqualTo("30A-123.45");
        assertThat(res.vehicleType()).isEqualTo(VehicleType.CAR);
    }

    @Test
    void registerVehicle_duplicatePlate_throwsConflict() {
        User user = mock(User.class);
        when(user.getUserId()).thenReturn(1L);
        Resident resident = mock(Resident.class);

        when(userRepository.findByEmailIgnoreCase("resident@bluemoon.vn")).thenReturn(Optional.of(user));
        when(residentRepository.findByUserUserId(1L)).thenReturn(Optional.of(resident));
        when(vehicleRepository.existsByLicensePlateIgnoreCase("30A-123.45")).thenReturn(true);

        CreateVehicleRequest req = new CreateVehicleRequest(null, VehicleType.CAR, "30A-123.45", "Honda");
        assertThatThrownBy(() -> vehicleService.registerVehicle(req, "resident@bluemoon.vn", false))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void registerVehicle_residentForAnotherResident_throwsForbidden() {
        User user = mock(User.class);
        when(user.getUserId()).thenReturn(1L);
        Resident ownResident = mock(Resident.class);
        when(ownResident.getResidentId()).thenReturn(10L);

        when(userRepository.findByEmailIgnoreCase("resident@bluemoon.vn")).thenReturn(Optional.of(user));
        when(residentRepository.findByUserUserId(1L)).thenReturn(Optional.of(ownResident));

        CreateVehicleRequest req = new CreateVehicleRequest(99L, VehicleType.MOTORBIKE, "29B1-99999", "Honda");
        assertThatThrownBy(() -> vehicleService.registerVehicle(req, "resident@bluemoon.vn", false))
                .isInstanceOf(ForbiddenException.class);
    }
}
