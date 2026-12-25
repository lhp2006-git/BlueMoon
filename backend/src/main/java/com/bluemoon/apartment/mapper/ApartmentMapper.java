package com.bluemoon.apartment.mapper;

import com.bluemoon.apartment.dto.ApartmentResidentResponse;
import com.bluemoon.apartment.dto.ApartmentResponse;
import com.bluemoon.apartment.dto.ContractResponse;
import com.bluemoon.apartment.dto.OwnershipResponse;
import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.entity.ApartmentOwnership;
import com.bluemoon.apartment.entity.ApartmentResident;
import com.bluemoon.apartment.entity.Contract;
import org.springframework.stereotype.Component;

@Component
public class ApartmentMapper {

    public ApartmentResponse toResponse(Apartment entity) {
        return toResponse(entity, 0L);
    }

    public ApartmentResponse toResponse(Apartment entity, long currentResidentCount) {
        return new ApartmentResponse(
                entity.getApartmentId(),
                entity.getBuilding().getBuildingId(),
                entity.getBuilding().getBuildingCode(),
                entity.getBuilding().getBuildingName(),
                entity.getApartmentCode(),
                entity.getFloorNumber(),
                entity.getAreaM2(),
                entity.getBedroomCount(),
                entity.getStatus(),
                currentResidentCount,
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public OwnershipResponse toOwnershipResponse(ApartmentOwnership entity) {
        return new OwnershipResponse(
                entity.getOwnershipId(),
                entity.getApartment().getApartmentId(),
                entity.getResident().getResidentId(),
                entity.getOwnershipShare(),
                entity.getValidFrom(),
                entity.getValidTo()
        );
    }

    public ContractResponse toContractResponse(Contract entity) {
        return new ContractResponse(
                entity.getContractId(),
                entity.getApartment().getApartmentId(),
                entity.getLessorResident().getResidentId(),
                entity.getTenantResident().getResidentId(),
                entity.getContractNumber(),
                entity.getStartDate(),
                entity.getEndDate(),
                entity.getMonthlyRent(),
                entity.getDepositAmount(),
                entity.getContractStatus(),
                entity.getNotes()
        );
    }

    public ApartmentResidentResponse toApartmentResidentResponse(ApartmentResident entity) {
        return new ApartmentResidentResponse(
                entity.getApartmentResidentId(),
                entity.getApartment().getApartmentId(),
                entity.getResident().getResidentId(),
                entity.getResident().getFullName(),
                entity.getContract() != null ? entity.getContract().getContractId() : null,
                entity.getRelationType(),
                entity.getMoveInDate(),
                entity.getMoveOutDate(),
                entity.getResidentStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
