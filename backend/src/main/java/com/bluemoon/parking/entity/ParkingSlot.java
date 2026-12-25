package com.bluemoon.parking.entity;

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
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(
        name = "parking_slots",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_parking_slots__building_slot", columnNames = {"building_id", "slot_code"})
        }
)
public class ParkingSlot extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "parking_slot_id")
    private Long parkingSlotId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "building_id", nullable = false)
    private Building building;

    @Column(name = "slot_code", nullable = false, length = 30)
    private String slotCode;

    @Column(name = "floor_or_zone", nullable = false, length = 50)
    private String floorOrZone;

    @Enumerated(EnumType.STRING)
    @Column(name = "vehicle_type_supported", nullable = false, length = 30)
    private VehicleType vehicleTypeSupported;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ParkingSlotStatus status = ParkingSlotStatus.AVAILABLE;

    protected ParkingSlot() {
    }

    public static ParkingSlot create(
            Building building,
            String slotCode,
            String floorOrZone,
            VehicleType vehicleTypeSupported
    ) {
        ParkingSlot slot = new ParkingSlot();
        slot.building = building;
        slot.slotCode = slotCode;
        slot.floorOrZone = floorOrZone;
        slot.vehicleTypeSupported = vehicleTypeSupported;
        slot.status = ParkingSlotStatus.AVAILABLE;
        return slot;
    }

    public Long getParkingSlotId() {
        return parkingSlotId;
    }

    public Building getBuilding() {
        return building;
    }

    public String getSlotCode() {
        return slotCode;
    }

    public String getFloorOrZone() {
        return floorOrZone;
    }

    public VehicleType getVehicleTypeSupported() {
        return vehicleTypeSupported;
    }

    public ParkingSlotStatus getStatus() {
        return status;
    }

    public void setStatus(ParkingSlotStatus status) {
        this.status = status;
    }
}
