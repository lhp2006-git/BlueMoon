package com.bluemoon.parcel.repository;

import com.bluemoon.parcel.entity.Parcel;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ParcelRepository extends JpaRepository<Parcel, Long>, JpaSpecificationExecutor<Parcel> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Parcel p where p.id = :id")
    Optional<Parcel> findForUpdate(@Param("id") Long id);

    // Current ownership and occupancy only, including dated ownership intervals.
    @Query(value = """
        SELECT o.apartment_id FROM apartment_ownerships o
        JOIN residents r ON r.resident_id = o.resident_id
        WHERE r.user_id = :userId AND r.status = 'ACTIVE'
          AND o.valid_from <= CURRENT_DATE AND (o.valid_to IS NULL OR o.valid_to >= CURRENT_DATE)
        UNION
        SELECT a.apartment_id FROM apartment_residents a
        JOIN residents r ON r.resident_id = a.resident_id
        WHERE r.user_id = :userId AND r.status = 'ACTIVE' AND a.resident_status = 'ACTIVE'
          AND a.move_in_date <= CURRENT_DATE AND (a.move_out_date IS NULL OR a.move_out_date >= CURRENT_DATE)
        """, nativeQuery = true)
    List<Long> currentApartmentIds(@Param("userId") Long userId);

    @Query(value = """
        SELECT EXISTS (
          SELECT 1 FROM apartment_ownerships o JOIN residents r ON r.resident_id = o.resident_id
          WHERE o.apartment_id = :apartmentId AND o.resident_id = :residentId AND r.status = 'ACTIVE'
            AND o.valid_from <= CURRENT_DATE AND (o.valid_to IS NULL OR o.valid_to >= CURRENT_DATE)
          UNION ALL
          SELECT 1 FROM apartment_residents a JOIN residents r ON r.resident_id = a.resident_id
          WHERE a.apartment_id = :apartmentId AND a.resident_id = :residentId AND r.status = 'ACTIVE'
            AND a.resident_status = 'ACTIVE' AND a.move_in_date <= CURRENT_DATE
            AND (a.move_out_date IS NULL OR a.move_out_date >= CURRENT_DATE)
        )
        """, nativeQuery = true)
    boolean isCurrentRecipient(@Param("apartmentId") Long apartmentId, @Param("residentId") Long residentId);
}
