package com.bluemoon.building.repository;

import com.bluemoon.building.entity.Building;
import com.bluemoon.building.entity.BuildingStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;

public interface BuildingRepository extends JpaRepository<Building, Long> {

    Optional<Building> findByBuildingCodeIgnoreCase(String buildingCode);

    boolean existsByBuildingCodeIgnoreCase(String buildingCode);

    Page<Building> findByStatus(BuildingStatus status, Pageable pageable);

    Page<Building> findByBuildingIdIn(Collection<Long> buildingIds, Pageable pageable);

    @Query("""
            SELECT b FROM Building b
            WHERE (CAST(:keyword AS string) IS NULL
                   OR LOWER(b.buildingCode) LIKE LOWER(CONCAT('%', CAST(:keyword AS string), '%'))
                   OR LOWER(b.buildingName) LIKE LOWER(CONCAT('%', CAST(:keyword AS string), '%'))
                   OR LOWER(b.address) LIKE LOWER(CONCAT('%', CAST(:keyword AS string), '%')))
              AND (:status IS NULL OR b.status = :status)
            """)
    Page<Building> searchBuildings(
            @Param("keyword") String keyword,
            @Param("status") BuildingStatus status,
            Pageable pageable
    );

    @Query("""
            SELECT b FROM Building b
            WHERE b.buildingId IN :buildingIds
              AND (CAST(:keyword AS string) IS NULL
                   OR LOWER(b.buildingCode) LIKE LOWER(CONCAT('%', CAST(:keyword AS string), '%'))
                   OR LOWER(b.buildingName) LIKE LOWER(CONCAT('%', CAST(:keyword AS string), '%'))
                   OR LOWER(b.address) LIKE LOWER(CONCAT('%', CAST(:keyword AS string), '%')))
              AND (:status IS NULL OR b.status = :status)
            """)
    Page<Building> searchBuildingsByIds(
            @Param("buildingIds") Collection<Long> buildingIds,
            @Param("keyword") String keyword,
            @Param("status") BuildingStatus status,
            Pageable pageable
    );
}
