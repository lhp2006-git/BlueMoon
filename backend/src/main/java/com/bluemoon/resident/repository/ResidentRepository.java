package com.bluemoon.resident.repository;

import com.bluemoon.resident.entity.Resident;
import com.bluemoon.resident.entity.ResidentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ResidentRepository extends JpaRepository<Resident, Long> {

    @Query("""
        SELECT r FROM Resident r WHERE r.residentId IN (
          SELECT o.resident.residentId FROM ApartmentOwnership o
          WHERE o.apartment.building.buildingId IN :buildings AND o.validFrom <= CURRENT_DATE
            AND (o.validTo IS NULL OR o.validTo >= CURRENT_DATE)
        ) OR r.residentId IN (
          SELECT a.resident.residentId FROM ApartmentResident a
          WHERE a.apartment.building.buildingId IN :buildings AND a.residentStatus = com.bluemoon.apartment.entity.ResidencyStatus.ACTIVE
            AND a.moveInDate <= CURRENT_DATE AND (a.moveOutDate IS NULL OR a.moveOutDate >= CURRENT_DATE)
        )
        """)
    java.util.List<Resident> findForBuildings(@Param("buildings") java.util.List<Long> buildings);

    @Query("""
        SELECT r FROM Resident r WHERE r.residentId IN :ids
          AND (CAST(:keyword AS string) IS NULL
            OR LOWER(r.fullName) LIKE LOWER(CONCAT('%', CAST(:keyword AS string), '%'))
            OR (r.phone IS NOT NULL AND LOWER(r.phone) LIKE LOWER(CONCAT('%', CAST(:keyword AS string), '%')))
            OR (r.email IS NOT NULL AND LOWER(r.email) LIKE LOWER(CONCAT('%', CAST(:keyword AS string), '%'))))
          AND (:status IS NULL OR r.status = :status)
          AND (:linked IS NULL OR (:linked = TRUE AND r.user IS NOT NULL) OR (:linked = FALSE AND r.user IS NULL))
        """)
    Page<Resident> searchScoped(@Param("ids") java.util.List<Long> ids, @Param("keyword") String keyword,
            @Param("status") ResidentStatus status, @Param("linked") Boolean linked, Pageable pageable);

    Optional<Resident> findByUserUserId(Long userId);

    boolean existsByUserUserId(Long userId);

    boolean existsByUserUserIdAndResidentIdNot(Long userId, Long residentId);

    Page<Resident> findByStatus(ResidentStatus status, Pageable pageable);

    Page<Resident> findByFullNameContainingIgnoreCase(String keyword, Pageable pageable);

    @Query("""
            SELECT r FROM Resident r
            WHERE (CAST(:keyword AS string) IS NULL
                   OR LOWER(r.fullName) LIKE LOWER(CONCAT('%', CAST(:keyword AS string), '%'))
                   OR (r.phone IS NOT NULL AND LOWER(r.phone) LIKE LOWER(CONCAT('%', CAST(:keyword AS string), '%')))
                   OR (r.email IS NOT NULL AND LOWER(r.email) LIKE LOWER(CONCAT('%', CAST(:keyword AS string), '%'))))
              AND (:status IS NULL OR r.status = :status)
              AND (:linkedToUser IS NULL
                   OR (:linkedToUser = TRUE AND r.user IS NOT NULL)
                   OR (:linkedToUser = FALSE AND r.user IS NULL))
            """)
    Page<Resident> searchResidents(
            @Param("keyword") String keyword,
            @Param("status") ResidentStatus status,
            @Param("linkedToUser") Boolean linkedToUser,
            Pageable pageable
    );
}
