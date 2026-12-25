package com.bluemoon.payment.repository;

import com.bluemoon.payment.entity.PaymentProvider;
import com.bluemoon.payment.entity.PaymentTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PaymentTransactionRepository extends JpaRepository<PaymentTransaction, Long> {

    Optional<PaymentTransaction> findByProviderAndProviderTransactionId(PaymentProvider provider, String providerTransactionId);

    List<PaymentTransaction> findByPaymentOrderPaymentOrderId(Long paymentOrderId);

    List<PaymentTransaction> findByPaymentOrderPaymentOrderIdIn(Collection<Long> paymentOrderIds);
}
