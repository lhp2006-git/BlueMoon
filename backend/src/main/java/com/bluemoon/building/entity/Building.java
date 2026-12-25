package com.bluemoon.building.entity;

import com.bluemoon.common.entity.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "buildings")
public class Building extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "building_id")
    private Long buildingId;

    @Column(name = "building_code", nullable = false, unique = true, length = 30)
    private String buildingCode;

    @Column(name = "building_name", nullable = false, length = 150)
    private String buildingName;

    @Column(name = "address", nullable = false, length = 255)
    private String address;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private BuildingStatus status = BuildingStatus.ACTIVE;

    protected Building() {
    }

    public static Building create(String buildingCode, String buildingName, String address) {
        Building building = new Building();
        building.buildingCode = buildingCode;
        building.buildingName = buildingName;
        building.address = address;
        building.status = BuildingStatus.ACTIVE;
        return building;
    }

    public Long getBuildingId() {
        return buildingId;
    }

    public String getBuildingCode() {
        return buildingCode;
    }

    public void setBuildingCode(String buildingCode) {
        this.buildingCode = buildingCode;
    }

    public String getBuildingName() {
        return buildingName;
    }

    public void setBuildingName(String buildingName) {
        this.buildingName = buildingName;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public BuildingStatus getStatus() {
        return status;
    }

    public void setStatus(BuildingStatus status) {
        this.status = status;
    }
}
