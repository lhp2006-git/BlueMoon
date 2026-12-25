package com.bluemoon.parking.repository;

import com.bluemoon.parking.entity.ParkingAssignment;
import com.bluemoon.parking.entity.ParkingAssignmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface ParkingAssignmentRepository extends JpaRepository<ParkingAssignment, Long> {

    List<ParkingAssignment> findByVehicleVehicleIdOrderByValidFromDesc(Long vehicleId);

    List<ParkingAssignment> findByParkingSlotParkingSlotIdOrderByValidFromDesc(Long parkingSlotId);

    List<ParkingAssignment> findByStatusOrderByValidFromDesc(ParkingAssignmentStatus status);

    @Query("""
            SELECT CASE WHEN COUNT(pa) > 0 THEN true ELSE false END
            FROM ParkingAssignment pa
            WHERE pa.parkingSlot.parkingSlotId = :parkingSlotId
              AND pa.status = com.bluemoon.parking.entity.ParkingAssignmentStatus.ACTIVE
              AND (CAST(:validTo AS timestamp) IS NULL OR pa.validFrom < :validTo)
              AND (pa.validTo IS NULL OR pa.validTo > :validFrom)
            """)
    boolean hasOverlappingActiveAssignment(
            @Param("parkingSlotId") Long parkingSlotId,
            @Param("validFrom") Instant validFrom,
            @Param("validTo") Instant validTo
    );
}
