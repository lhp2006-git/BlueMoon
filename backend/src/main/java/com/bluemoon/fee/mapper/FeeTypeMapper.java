package com.bluemoon.fee.mapper;

import com.bluemoon.fee.dto.FeeTypeResponse;
import com.bluemoon.fee.entity.FeeType;
import org.springframework.stereotype.Component;

@Component
public class FeeTypeMapper {

    public FeeTypeResponse toResponse(FeeType entity) {
        return new FeeTypeResponse(
                entity.getFeeTypeId(),
                entity.getBuilding() != null ? entity.getBuilding().getBuildingId() : null,
                entity.getFeeName(),
                entity.getDescription(),
                entity.getCalculationMethod(),
                entity.getUnitPrice(),
                entity.getEffectiveFrom(),
                entity.getEffectiveTo(),
                entity.getIsActive()
        );
    }
}
