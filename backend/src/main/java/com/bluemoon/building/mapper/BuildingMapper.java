package com.bluemoon.building.mapper;

import com.bluemoon.building.dto.BuildingResponse;
import com.bluemoon.building.dto.BuildingStatisticsResponse;
import com.bluemoon.building.entity.Building;
import org.springframework.stereotype.Component;

@Component
public class BuildingMapper {

    public BuildingResponse toResponse(Building entity) {
        return toResponse(entity, BuildingStatisticsResponse.empty(entity.getBuildingId()));
    }

    public BuildingResponse toResponse(Building entity, BuildingStatisticsResponse stats) {
        BuildingStatisticsResponse effectiveStats = stats != null
                ? stats
                : BuildingStatisticsResponse.empty(entity.getBuildingId());
        return new BuildingResponse(
                entity.getBuildingId(),
                entity.getBuildingCode(),
                entity.getBuildingName(),
                entity.getAddress(),
                entity.getStatus(),
                effectiveStats.numberOfFloors(),
                effectiveStats.totalApartments(),
                effectiveStats.occupiedApartments(),
                effectiveStats.vacantApartments(),
                effectiveStats.occupancyRate(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
