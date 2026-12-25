package com.bluemoon.fee.dto;

import com.bluemoon.fee.entity.FeeCalculationMethod;

import java.math.BigDecimal;
import java.time.LocalDate;

public record FeeTypeResponse(
        Long feeTypeId,
        Long buildingId,
        String feeName,
        String description,
        FeeCalculationMethod calculationMethod,
        BigDecimal unitPrice,
        LocalDate effectiveFrom,
        LocalDate effectiveTo,
        Boolean isActive
) {
}
