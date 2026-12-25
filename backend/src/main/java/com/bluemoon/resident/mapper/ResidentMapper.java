package com.bluemoon.resident.mapper;

import com.bluemoon.resident.dto.ResidentResponse;
import com.bluemoon.resident.entity.Resident;
import org.springframework.stereotype.Component;

@Component
public class ResidentMapper {

    public ResidentResponse toResponse(Resident entity) {
        return new ResidentResponse(
                entity.getResidentId(),
                entity.getUser() != null ? entity.getUser().getUserId() : null,
                entity.getFullName(),
                entity.getPhone(),
                entity.getEmail(),
                entity.getDateOfBirth(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
