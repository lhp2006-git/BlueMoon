package com.bluemoon.parking.repository;

import com.bluemoon.parking.entity.Vehicle;
import com.bluemoon.parking.entity.VehicleStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    boolean existsByLicensePlateIgnoreCase(String licensePlate);

    Optional<Vehicle> findByLicensePlateIgnoreCase(String licensePlate);

    List<Vehicle> findByResidentResidentIdOrderByCreatedAtDesc(Long residentId);

    List<Vehicle> findByStatusOrderByCreatedAtDesc(VehicleStatus status);
}
