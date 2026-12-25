package com.bluemoon.parking.repository;

import com.bluemoon.parking.entity.ParkingSlot;
import com.bluemoon.parking.entity.ParkingSlotStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import java.util.Optional;

import java.util.List;

public interface ParkingSlotRepository extends JpaRepository<ParkingSlot, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from ParkingSlot s where s.parkingSlotId = :id")
    Optional<ParkingSlot> findByIdForUpdate(@Param("id") Long id);

    boolean existsByBuildingBuildingIdAndSlotCodeIgnoreCase(Long buildingId, String slotCode);

    List<ParkingSlot> findByBuildingBuildingIdOrderBySlotCodeAsc(Long buildingId);

    List<ParkingSlot> findByBuildingBuildingIdAndStatusOrderBySlotCodeAsc(Long buildingId, ParkingSlotStatus status);
}
