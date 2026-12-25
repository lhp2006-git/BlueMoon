package com.bluemoon.building.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class BuildingUserRoleId implements Serializable {

    @Column(name = "building_id", nullable = false)
    private Long buildingId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "role_id", nullable = false)
    private Long roleId;

    protected BuildingUserRoleId() {
    }

    public BuildingUserRoleId(Long buildingId, Long userId, Long roleId) {
        this.buildingId = buildingId;
        this.userId = userId;
        this.roleId = roleId;
    }

    public Long getBuildingId() {
        return buildingId;
    }

    public Long getUserId() {
        return userId;
    }

    public Long getRoleId() {
        return roleId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BuildingUserRoleId that)) return false;
        return Objects.equals(buildingId, that.buildingId)
                && Objects.equals(userId, that.userId)
                && Objects.equals(roleId, that.roleId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(buildingId, userId, roleId);
    }
}
