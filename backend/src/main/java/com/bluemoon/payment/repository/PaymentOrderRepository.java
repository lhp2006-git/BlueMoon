package com.bluemoon.payment.repository;

import com.bluemoon.payment.entity.PaymentOrder;
import com.bluemoon.payment.entity.PaymentOrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PaymentOrderRepository extends JpaRepository<PaymentOrder, Long> {

    Optional<PaymentOrder> findByOrderCode(String orderCode);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM PaymentOrder o WHERE o.orderCode = :orderCode")
    Optional<PaymentOrder> findByOrderCodeForUpdate(@Param("orderCode") String orderCode);

    Optional<PaymentOrder> findByIdempotencyKey(String idempotencyKey);

    Page<PaymentOrder> findByInvoiceInvoiceId(Long invoiceId, Pageable pageable);

    Page<PaymentOrder> findByPaymentStatus(PaymentOrderStatus paymentStatus, Pageable pageable);

    List<PaymentOrder> findByInvoiceApartmentApartmentIdAndPaymentStatus(
            Long apartmentId,
            PaymentOrderStatus paymentStatus
    );
}
