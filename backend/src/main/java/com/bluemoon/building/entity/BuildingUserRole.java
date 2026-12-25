package com.bluemoon.building.entity;

import com.bluemoon.user.entity.Role;
import com.bluemoon.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(name = "building_user_roles")
public class BuildingUserRole {

    @EmbeddedId
    private BuildingUserRoleId id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("buildingId")
    @JoinColumn(name = "building_id", nullable = false)
    private Building building;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("userId")
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("roleId")
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;

    @Column(name = "assigned_at", nullable = false)
    private Instant assignedAt = Instant.now();

    protected BuildingUserRole() {
    }

    public BuildingUserRole(Building building, User user, Role role) {
        this.id = new BuildingUserRoleId(building.getBuildingId(), user.getUserId(), role.getRoleId());
        this.building = building;
        this.user = user;
        this.role = role;
        this.assignedAt = Instant.now();
    }

    public BuildingUserRoleId getId() {
        return id;
    }

    public Building getBuilding() {
        return building;
    }

    public User getUser() {
        return user;
    }

    public Role getRole() {
        return role;
    }

    public Instant getAssignedAt() {
        return assignedAt;
    }

    public void setAssignedAt(Instant assignedAt) {
        this.assignedAt = assignedAt;
    }
}
