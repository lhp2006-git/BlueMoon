package com.bluemoon.invoice.mapper;

import com.bluemoon.invoice.dto.InvoiceDetailResponse;
import com.bluemoon.invoice.dto.InvoiceResponse;
import com.bluemoon.invoice.entity.Invoice;
import com.bluemoon.invoice.entity.InvoiceDetail;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class InvoiceMapper {

    public InvoiceDetailResponse toDetailResponse(InvoiceDetail detail) {
        return new InvoiceDetailResponse(
                detail.getInvoiceDetailId(),
                detail.getFeeType().getFeeTypeId(),
                detail.getFeeNameSnapshot(),
                detail.getCalculationMethodSnapshot(),
                detail.getQuantity(),
                detail.getUnitPrice(),
                detail.getAmount(),
                detail.getDescription()
        );
    }

    public InvoiceResponse toResponse(Invoice entity, List<InvoiceDetail> details) {
        BigDecimal remaining = entity.getTotalAmount().subtract(entity.getPaidAmount());
        List<InvoiceDetailResponse> detailResponses = details == null
                ? List.of()
                : details.stream().map(this::toDetailResponse).toList();
        return new InvoiceResponse(
                entity.getInvoiceId(),
                entity.getApartment().getApartmentId(),
                entity.getInvoiceNumber(),
                entity.getBillingPeriod(),
                entity.getIssueDate(),
                entity.getDueDate(),
                entity.getTotalAmount(),
                entity.getPaidAmount(),
                remaining,
                entity.getInvoiceStatus(),
                entity.getNotes(),
                detailResponses,
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
