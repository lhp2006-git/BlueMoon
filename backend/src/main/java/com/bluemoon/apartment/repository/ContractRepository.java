package com.bluemoon.apartment.repository;

import com.bluemoon.apartment.entity.Contract;
import com.bluemoon.apartment.entity.ContractStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ContractRepository extends JpaRepository<Contract, Long> {

    Optional<Contract> findByContractNumber(String contractNumber);

    boolean existsByContractNumber(String contractNumber);

    Page<Contract> findByApartmentApartmentId(Long apartmentId, Pageable pageable);

    Page<Contract> findByContractStatus(ContractStatus contractStatus, Pageable pageable);

    List<Contract> findByApartmentApartmentIdAndContractStatus(Long apartmentId, ContractStatus contractStatus);

    @Query("""
            SELECT c FROM Contract c
            WHERE (:apartmentId IS NULL OR c.apartment.apartmentId = :apartmentId)
              AND (:status IS NULL OR c.contractStatus = :status)
              AND (:residentId IS NULL
                   OR c.lessorResident.residentId = :residentId
                   OR c.tenantResident.residentId = :residentId)
            """)
    Page<Contract> searchContracts(
            @Param("apartmentId") Long apartmentId,
            @Param("status") ContractStatus status,
            @Param("residentId") Long residentId,
            Pageable pageable
    );

    @Query("""
            SELECT c FROM Contract c
            WHERE c.apartment.building.buildingId IN :buildingIds
              AND (:apartmentId IS NULL OR c.apartment.apartmentId = :apartmentId)
              AND (:status IS NULL OR c.contractStatus = :status)
              AND (:residentId IS NULL
                   OR c.lessorResident.residentId = :residentId
                   OR c.tenantResident.residentId = :residentId)
            """)
    Page<Contract> searchContractsByBuildings(
            @Param("buildingIds") List<Long> buildingIds,
            @Param("apartmentId") Long apartmentId,
            @Param("status") ContractStatus status,
            @Param("residentId") Long residentId,
            Pageable pageable
    );

    @Query("""
            SELECT c FROM Contract c
            WHERE (c.lessorResident.residentId = :residentId OR c.tenantResident.residentId = :residentId)
              AND (:apartmentId IS NULL OR c.apartment.apartmentId = :apartmentId)
              AND (:status IS NULL OR c.contractStatus = :status)
            """)
    Page<Contract> searchContractsForResident(
            @Param("residentId") Long residentId,
            @Param("apartmentId") Long apartmentId,
            @Param("status") ContractStatus status,
            Pageable pageable
    );
}
