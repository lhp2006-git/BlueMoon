package com.bluemoon.invoice.repository;

import com.bluemoon.invoice.entity.Invoice;
import com.bluemoon.invoice.entity.InvoiceStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Invoice i WHERE i.invoiceId = :invoiceId")
    Optional<Invoice> findByIdForUpdate(@Param("invoiceId") Long invoiceId);

    Optional<Invoice> findByInvoiceNumber(String invoiceNumber);

    boolean existsByInvoiceNumber(String invoiceNumber);

    boolean existsByApartmentApartmentIdAndBillingPeriodAndInvoiceStatusNot(
            Long apartmentId,
            LocalDate billingPeriod,
            InvoiceStatus excludedStatus
    );

    List<Invoice> findByApartmentApartmentIdAndInvoiceStatusNot(Long apartmentId, InvoiceStatus excludedStatus);

    Page<Invoice> findByApartmentApartmentId(Long apartmentId, Pageable pageable);

    Page<Invoice> findByBillingPeriodAndInvoiceStatus(LocalDate billingPeriod, InvoiceStatus invoiceStatus, Pageable pageable);

    @Query("""
            SELECT i FROM Invoice i
            WHERE (:apartmentId IS NULL OR i.apartment.apartmentId = :apartmentId)
              AND (CAST(:billingPeriod AS date) IS NULL OR i.billingPeriod = :billingPeriod)
              AND (:status IS NULL OR i.invoiceStatus = :status)
            """)
    Page<Invoice> searchInvoices(
            @Param("apartmentId") Long apartmentId,
            @Param("billingPeriod") LocalDate billingPeriod,
            @Param("status") InvoiceStatus status,
            Pageable pageable
    );

    @Query("""
            SELECT i FROM Invoice i
            WHERE i.apartment.building.buildingId IN :buildingIds
              AND (:apartmentId IS NULL OR i.apartment.apartmentId = :apartmentId)
              AND (CAST(:billingPeriod AS date) IS NULL OR i.billingPeriod = :billingPeriod)
              AND (:status IS NULL OR i.invoiceStatus = :status)
            """)
    Page<Invoice> searchInvoicesByBuildings(
            @Param("buildingIds") List<Long> buildingIds,
            @Param("apartmentId") Long apartmentId,
            @Param("billingPeriod") LocalDate billingPeriod,
            @Param("status") InvoiceStatus status,
            Pageable pageable
    );

    @Query("""
            SELECT i FROM Invoice i
            WHERE i.apartment.apartmentId IN :apartmentIds
              AND (CAST(:billingPeriod AS date) IS NULL OR i.billingPeriod = :billingPeriod)
              AND (:status IS NULL OR i.invoiceStatus = :status)
            """)
    Page<Invoice> searchInvoicesForApartments(
            @Param("apartmentIds") List<Long> apartmentIds,
            @Param("billingPeriod") LocalDate billingPeriod,
            @Param("status") InvoiceStatus status,
            Pageable pageable
    );
}
