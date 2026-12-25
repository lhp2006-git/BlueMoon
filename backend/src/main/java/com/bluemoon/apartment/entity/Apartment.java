package com.bluemoon.apartment.entity;

import com.bluemoon.building.entity.Building;
import com.bluemoon.common.entity.AuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

@Entity
@Table(name = "apartments")
public class Apartment extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "apartment_id")
    private Long apartmentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "building_id", nullable = false)
    private Building building;

    @Column(name = "apartment_code", nullable = false, length = 30)
    private String apartmentCode;

    @Column(name = "floor_number", nullable = false)
    private Integer floorNumber;

    @Column(name = "area_m2", nullable = false, precision = 8, scale = 2)
    private BigDecimal areaM2;

    @Column(name = "bedroom_count", nullable = false)
    private Integer bedroomCount = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ApartmentStatus status = ApartmentStatus.VACANT;

    protected Apartment() {
    }

    public static Apartment create(
            Building building,
            String apartmentCode,
            Integer floorNumber,
            BigDecimal areaM2,
            Integer bedroomCount
    ) {
        Apartment apartment = new Apartment();
        apartment.building = building;
        apartment.apartmentCode = apartmentCode;
        apartment.floorNumber = floorNumber;
        apartment.areaM2 = areaM2;
        apartment.bedroomCount = bedroomCount;
        apartment.status = ApartmentStatus.VACANT;
        return apartment;
    }

    public Long getApartmentId() {
        return apartmentId;
    }

    public Building getBuilding() {
        return building;
    }

    public void setBuilding(Building building) {
        this.building = building;
    }

    public String getApartmentCode() {
        return apartmentCode;
    }

    public void setApartmentCode(String apartmentCode) {
        this.apartmentCode = apartmentCode;
    }

    public Integer getFloorNumber() {
        return floorNumber;
    }

    public void setFloorNumber(Integer floorNumber) {
        this.floorNumber = floorNumber;
    }

    public BigDecimal getAreaM2() {
        return areaM2;
    }

    public void setAreaM2(BigDecimal areaM2) {
        this.areaM2 = areaM2;
    }

    public Integer getBedroomCount() {
        return bedroomCount;
    }

    public void setBedroomCount(Integer bedroomCount) {
        this.bedroomCount = bedroomCount;
    }

    public ApartmentStatus getStatus() {
        return status;
    }

    public void setStatus(ApartmentStatus status) {
        this.status = status;
    }
}
