package com.bluemoon.parking.entity;

import com.bluemoon.common.entity.AuditableEntity;
import com.bluemoon.resident.entity.Resident;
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

@Entity
@Table(name = "vehicles")
public class Vehicle extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "vehicle_id")
    private Long vehicleId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resident_id", nullable = false)
    private Resident resident;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type", nullable = false, length = 30)
    private VehicleType vehicleType;

    @Column(name = "license_plate", nullable = false, unique = true, length = 30)
    private String licensePlate;

    @Column(name = "brand_model", length = 100)
    private String brandModel;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private VehicleStatus status = VehicleStatus.PENDING;

    protected Vehicle() {
    }

    public static Vehicle create(
            Resident resident,
            VehicleType vehicleType,
            String licensePlate,
            String brandModel
    ) {
        Vehicle vehicle = new Vehicle();
        vehicle.resident = resident;
        vehicle.vehicleType = vehicleType;
        vehicle.licensePlate = licensePlate;
        vehicle.brandModel = brandModel;
        vehicle.status = VehicleStatus.PENDING;
        return vehicle;
    }

    public Long getVehicleId() {
        return vehicleId;
    }

    public Resident getResident() {
        return resident;
    }

    public VehicleType getVehicleType() {
        return vehicleType;
    }

    public String getLicensePlate() {
        return licensePlate;
    }

    public String getBrandModel() {
        return brandModel;
    }

    public VehicleStatus getStatus() {
        return status;
    }

    public void updateDetails(VehicleType vehicleType, String licensePlate, String brandModel) {
        this.vehicleType = vehicleType;
        this.licensePlate = licensePlate;
        this.brandModel = brandModel;
    }

    public void setStatus(VehicleStatus status) {
        this.status = status;
    }
}
