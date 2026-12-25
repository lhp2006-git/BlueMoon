package com.bluemoon.facility.repository;

import com.bluemoon.facility.entity.Facility;
import com.bluemoon.facility.entity.FacilityStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface FacilityRepository extends JpaRepository<Facility, Long>, JpaSpecificationExecutor<Facility> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT f FROM Facility f WHERE f.facilityId = :facilityId")
    Optional<Facility> findByIdForUpdate(@Param("facilityId") Long facilityId);

    @Query("""
            SELECT f FROM Facility f
            LEFT JOIN f.building b
            WHERE (:buildingId IS NULL OR b.buildingId = :buildingId)
              AND (:status IS NULL OR f.status = :status)
            """)
    Page<Facility> search(
            @Param("buildingId") Long buildingId,
            @Param("status") FacilityStatus status,
            Pageable pageable
    );
}
