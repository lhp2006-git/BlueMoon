package com.bluemoon.invoice.repository;

import com.bluemoon.invoice.entity.InvoiceDetail;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface InvoiceDetailRepository extends JpaRepository<InvoiceDetail, Long> {

    @EntityGraph(attributePaths = {"feeType"})
    List<InvoiceDetail> findByInvoiceInvoiceId(Long invoiceId);

    @EntityGraph(attributePaths = {"feeType"})
    List<InvoiceDetail> findByInvoiceInvoiceIdIn(Collection<Long> invoiceIds);
}
