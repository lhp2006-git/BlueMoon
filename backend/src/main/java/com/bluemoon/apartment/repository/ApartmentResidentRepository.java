package com.bluemoon.apartment.repository;

import com.bluemoon.apartment.entity.ApartmentResident;
import com.bluemoon.apartment.entity.RelationType;
import com.bluemoon.apartment.entity.ResidencyStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ApartmentResidentRepository extends JpaRepository<ApartmentResident, Long> {

    interface ApartmentResidentCountProjection {
        Long getApartmentId();

        Long getActiveCount();
    }

    List<ApartmentResident> findByApartmentApartmentIdAndResidentStatus(Long apartmentId, ResidencyStatus residentStatus);

    long countByApartmentApartmentIdAndResidentStatus(Long apartmentId, ResidencyStatus residentStatus);

    @Query("""
            SELECT ar.apartment.apartmentId AS apartmentId, COUNT(ar) AS activeCount
            FROM ApartmentResident ar
            WHERE ar.apartment.apartmentId IN :apartmentIds
              AND ar.residentStatus = :status
            GROUP BY ar.apartment.apartmentId
            """)
    List<ApartmentResidentCountProjection> countByApartmentIdsAndStatus(
            @Param("apartmentIds") Collection<Long> apartmentIds,
            @Param("status") ResidencyStatus status
    );

    @EntityGraph(attributePaths = {"resident"})
    Page<ApartmentResident> findByApartmentApartmentId(Long apartmentId, Pageable pageable);

    @EntityGraph(attributePaths = {"resident"})
    Page<ApartmentResident> findByResidentResidentId(Long residentId, Pageable pageable);

    List<ApartmentResident> findByResidentResidentId(Long residentId);

    @EntityGraph(attributePaths = {"resident"})
    @Query("""
            SELECT ar FROM ApartmentResident ar
            WHERE ar.apartment.apartmentId = :apartmentId
              AND (:status IS NULL OR ar.residentStatus = :status)
              AND (:relationType IS NULL OR ar.relationType = :relationType)
            """)
    Page<ApartmentResident> searchByApartment(
            @Param("apartmentId") Long apartmentId,
            @Param("status") ResidencyStatus status,
            @Param("relationType") RelationType relationType,
            Pageable pageable
    );
}
