package com.bluemoon.facility.repository;

import com.bluemoon.facility.entity.BookingStatus;
import com.bluemoon.facility.entity.FacilityBooking;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface FacilityBookingRepository extends JpaRepository<FacilityBooking, Long> {

    @Query("""
            SELECT CASE WHEN COUNT(fb) > 0 THEN true ELSE false END
            FROM FacilityBooking fb
            WHERE fb.facility.facilityId = :facilityId
              AND fb.status IN :statuses
              AND fb.startTime < :endTime
              AND fb.endTime > :startTime
            """)
    boolean existsOverlappingBooking(
            @Param("facilityId") Long facilityId,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime,
            @Param("statuses") Collection<BookingStatus> statuses
    );

    @Query("""
            SELECT CASE WHEN COUNT(fb) > 0 THEN true ELSE false END
            FROM FacilityBooking fb
            WHERE fb.facility.facilityId = :facilityId
              AND fb.bookingId <> :excludeBookingId
              AND fb.status IN :statuses
              AND fb.startTime < :endTime
              AND fb.endTime > :startTime
            """)
    boolean existsOverlappingBookingExcluding(
            @Param("facilityId") Long facilityId,
            @Param("excludeBookingId") Long excludeBookingId,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime,
            @Param("statuses") Collection<BookingStatus> statuses
    );

    @Query("""
            SELECT fb FROM FacilityBooking fb
            WHERE fb.facility.facilityId = :facilityId
              AND fb.status IN :statuses
              AND fb.startTime < :toTime
              AND fb.endTime > :fromTime
            ORDER BY fb.startTime ASC
            """)
    List<FacilityBooking> findActiveSlotsInRange(
            @Param("facilityId") Long facilityId,
            @Param("fromTime") Instant fromTime,
            @Param("toTime") Instant toTime,
            @Param("statuses") Collection<BookingStatus> statuses
    );

    Page<FacilityBooking> findByBookedByUserUserId(Long userId, Pageable pageable);

    @Query("""
            SELECT fb FROM FacilityBooking fb
            WHERE (:facilityId IS NULL OR fb.facility.facilityId = :facilityId)
              AND (:status IS NULL OR fb.status = :status)
            """)
    Page<FacilityBooking> searchAll(
            @Param("facilityId") Long facilityId,
            @Param("status") BookingStatus status,
            Pageable pageable
    );

    @Query("""
            SELECT fb FROM FacilityBooking fb
            LEFT JOIN fb.facility.building b
            WHERE (b IS NULL OR b.buildingId IN :buildingIds)
              AND (:facilityId IS NULL OR fb.facility.facilityId = :facilityId)
              AND (:status IS NULL OR fb.status = :status)
            """)
    Page<FacilityBooking> searchForBuildings(
            @Param("buildingIds") Collection<Long> buildingIds,
            @Param("facilityId") Long facilityId,
            @Param("status") BookingStatus status,
            Pageable pageable
    );
}
