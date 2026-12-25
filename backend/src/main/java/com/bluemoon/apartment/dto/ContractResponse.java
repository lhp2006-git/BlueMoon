package com.bluemoon.apartment.dto;

import com.bluemoon.apartment.entity.ContractStatus;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ContractResponse(
        Long contractId,
        Long apartmentId,
        Long lessorResidentId,
        Long tenantResidentId,
        String contractNumber,
        LocalDate startDate,
        LocalDate endDate,
        BigDecimal monthlyRent,
        BigDecimal depositAmount,
        ContractStatus contractStatus,
        String notes
) {
}
