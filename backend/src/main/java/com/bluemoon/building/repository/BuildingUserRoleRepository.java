package com.bluemoon.building.repository;

import com.bluemoon.building.entity.BuildingUserRole;
import com.bluemoon.building.entity.BuildingUserRoleId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

import java.util.List;

public interface BuildingUserRoleRepository extends JpaRepository<BuildingUserRole, BuildingUserRoleId> {

    @EntityGraph(attributePaths = {"role", "building"})
    List<BuildingUserRole> findByIdUserId(Long userId);

    List<BuildingUserRole> findByIdBuildingId(Long buildingId);

    boolean existsByIdBuildingIdAndIdUserIdAndRoleRoleCode(Long buildingId, Long userId, String roleCode);
}
