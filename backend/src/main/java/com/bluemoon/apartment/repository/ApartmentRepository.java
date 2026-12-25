package com.bluemoon.apartment.repository;

import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.entity.ApartmentStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ApartmentRepository extends JpaRepository<Apartment, Long> {

    interface BuildingStatsProjection {
        Long getBuildingId();

        Integer getNumberOfFloors();

        Long getTotalApartments();

        Long getOccupiedApartments();

        Long getVacantApartments();

        Long getMaintenanceApartments();
    }

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Apartment a WHERE a.apartmentId = :apartmentId")
    Optional<Apartment> findByIdForUpdate(@Param("apartmentId") Long apartmentId);

    Optional<Apartment> findByBuildingBuildingIdAndApartmentCodeIgnoreCase(Long buildingId, String apartmentCode);

    boolean existsByBuildingBuildingIdAndApartmentCodeIgnoreCase(Long buildingId, String apartmentCode);

    Page<Apartment> findByBuildingBuildingId(Long buildingId, Pageable pageable);

    Page<Apartment> findByBuildingBuildingIdAndStatus(Long buildingId, ApartmentStatus status, Pageable pageable);

    @EntityGraph(attributePaths = {"building"})
    @Query("""
            SELECT a FROM Apartment a
            WHERE a.building.buildingId = :buildingId
              AND (CAST(:apartmentCode AS string) IS NULL OR LOWER(a.apartmentCode) LIKE LOWER(CONCAT('%', CAST(:apartmentCode AS string), '%')))
              AND (:floorNumber IS NULL OR a.floorNumber = :floorNumber)
              AND (:status IS NULL OR a.status = :status)
            """)
    Page<Apartment> searchByBuilding(
            @Param("buildingId") Long buildingId,
            @Param("apartmentCode") String apartmentCode,
            @Param("floorNumber") Integer floorNumber,
            @Param("status") ApartmentStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"building"})
    @Query("""
            SELECT a FROM Apartment a
            WHERE (:buildingId IS NULL OR a.building.buildingId = :buildingId)
              AND (CAST(:apartmentCode AS string) IS NULL OR LOWER(a.apartmentCode) LIKE LOWER(CONCAT('%', CAST(:apartmentCode AS string), '%')))
              AND (:floorNumber IS NULL OR a.floorNumber = :floorNumber)
              AND (:status IS NULL OR a.status = :status)
            """)
    Page<Apartment> searchAll(
            @Param("buildingId") Long buildingId,
            @Param("apartmentCode") String apartmentCode,
            @Param("floorNumber") Integer floorNumber,
            @Param("status") ApartmentStatus status,
            Pageable pageable
    );

    @EntityGraph(attributePaths = {"building"})
    @Query("""
            SELECT a FROM Apartment a
            WHERE a.building.buildingId IN :buildingIds
              AND (:buildingId IS NULL OR a.building.buildingId = :buildingId)
              AND (CAST(:apartmentCode AS string) IS NULL OR LOWER(a.apartmentCode) LIKE LOWER(CONCAT('%', CAST(:apartmentCode AS string), '%')))
              AND (:floorNumber IS NULL OR a.floorNumber = :floorNumber)
              AND (:status IS NULL OR a.status = :status)
            """)
    Page<Apartment> searchByBuildings(
            @Param("buildingIds") Collection<Long> buildingIds,
            @Param("buildingId") Long buildingId,
            @Param("apartmentCode") String apartmentCode,
            @Param("floorNumber") Integer floorNumber,
            @Param("status") ApartmentStatus status,
            Pageable pageable
    );

    @Query("""
            SELECT a.building.buildingId AS buildingId,
                   COALESCE(MAX(CASE WHEN a.status <> com.bluemoon.apartment.entity.ApartmentStatus.INACTIVE THEN a.floorNumber ELSE 0 END), 0) AS numberOfFloors,
                   SUM(CASE WHEN a.status <> com.bluemoon.apartment.entity.ApartmentStatus.INACTIVE THEN 1L ELSE 0L END) AS totalApartments,
                   SUM(CASE WHEN a.status <> com.bluemoon.apartment.entity.ApartmentStatus.INACTIVE
                                 AND (a.status = com.bluemoon.apartment.entity.ApartmentStatus.OCCUPIED
                                      OR EXISTS (SELECT 1 FROM ApartmentResident ar
                                                 WHERE ar.apartment = a
                                                   AND ar.residentStatus = com.bluemoon.apartment.entity.ResidencyStatus.ACTIVE))
                            THEN 1L ELSE 0L END) AS occupiedApartments,
                   SUM(CASE WHEN a.status = com.bluemoon.apartment.entity.ApartmentStatus.VACANT
                                 AND NOT EXISTS (SELECT 1 FROM ApartmentResident ar
                                                 WHERE ar.apartment = a
                                                   AND ar.residentStatus = com.bluemoon.apartment.entity.ResidencyStatus.ACTIVE)
                            THEN 1L ELSE 0L END) AS vacantApartments,
                   SUM(CASE WHEN a.status = com.bluemoon.apartment.entity.ApartmentStatus.MAINTENANCE
                                 AND NOT EXISTS (SELECT 1 FROM ApartmentResident ar
                                                 WHERE ar.apartment = a
                                                   AND ar.residentStatus = com.bluemoon.apartment.entity.ResidencyStatus.ACTIVE)
                            THEN 1L ELSE 0L END) AS maintenanceApartments
            FROM Apartment a
            WHERE a.building.buildingId IN :buildingIds
            GROUP BY a.building.buildingId
            """)
    List<BuildingStatsProjection> findBuildingStatisticsByBuildingIds(@Param("buildingIds") Collection<Long> buildingIds);
}
