package com.bluemoon.fee.repository;

import com.bluemoon.fee.entity.FeeCalculationMethod;
import com.bluemoon.fee.entity.FeeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface FeeTypeRepository extends JpaRepository<FeeType, Long> {

    List<FeeType> findByBuildingBuildingIdAndIsActiveTrue(Long buildingId);

    List<FeeType> findByBuildingIsNullAndIsActiveTrue();

    Page<FeeType> findByIsActive(Boolean isActive, Pageable pageable);

    @Query("""
            SELECT f FROM FeeType f
            WHERE f.isActive = TRUE
              AND LOWER(f.feeName) = LOWER(:feeName)
              AND ((:buildingId IS NULL AND f.building IS NULL)
                   OR (:buildingId IS NOT NULL AND f.building.buildingId = :buildingId))
            """)
    List<FeeType> findActiveByScopeAndName(
            @Param("buildingId") Long buildingId,
            @Param("feeName") String feeName
    );

    @Query("""
            SELECT f FROM FeeType f
            WHERE (:buildingId IS NULL OR f.building.buildingId = :buildingId OR (:includeGlobal = TRUE AND f.building IS NULL))
              AND (:calculationMethod IS NULL OR f.calculationMethod = :calculationMethod)
              AND (:isActive IS NULL OR f.isActive = :isActive)
              AND (CAST(:effectiveDate AS date) IS NULL
                   OR (f.effectiveFrom <= :effectiveDate
                       AND (f.effectiveTo IS NULL OR f.effectiveTo >= :effectiveDate)))
            """)
    Page<FeeType> searchFeeTypes(
            @Param("buildingId") Long buildingId,
            @Param("includeGlobal") boolean includeGlobal,
            @Param("calculationMethod") FeeCalculationMethod calculationMethod,
            @Param("isActive") Boolean isActive,
            @Param("effectiveDate") LocalDate effectiveDate,
            Pageable pageable
    );

    @Query("""
        SELECT f FROM FeeType f
        WHERE (f.building IS NULL OR f.building.buildingId IN :buildingIds)
          AND (:calculationMethod IS NULL OR f.calculationMethod = :calculationMethod)
          AND (:isActive IS NULL OR f.isActive = :isActive)
          AND (:effectiveDate IS NULL OR (f.effectiveFrom <= :effectiveDate AND (f.effectiveTo IS NULL OR f.effectiveTo >= :effectiveDate)))
        """)
    Page<FeeType> searchFeeTypesForBuildings(@Param("buildingIds") List<Long> buildingIds,
            @Param("calculationMethod") FeeCalculationMethod calculationMethod, @Param("isActive") Boolean isActive,
            @Param("effectiveDate") LocalDate effectiveDate, Pageable pageable);
}
