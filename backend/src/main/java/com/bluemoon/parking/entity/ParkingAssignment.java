package com.bluemoon.parking.entity;

import com.bluemoon.common.entity.AuditableEntity;
import com.bluemoon.user.entity.User;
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

import java.time.Instant;

@Entity
@Table(name = "parking_assignments")
public class ParkingAssignment extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "assignment_id")
    private Long assignmentId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "vehicle_id", nullable = false)
    private Vehicle vehicle;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "parking_slot_id", nullable = false)
    private ParkingSlot parkingSlot;

    @Column(name = "valid_from", nullable = false)
    private Instant validFrom;

    @Column(name = "valid_to")
    private Instant validTo;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ParkingAssignmentStatus status = ParkingAssignmentStatus.ACTIVE;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "approved_by_user_id", nullable = false)
    private User approvedByUser;

    protected ParkingAssignment() {
    }

    public static ParkingAssignment create(
            Vehicle vehicle,
            ParkingSlot parkingSlot,
            Instant validFrom,
            Instant validTo,
            User approvedByUser
    ) {
        ParkingAssignment assignment = new ParkingAssignment();
        assignment.vehicle = vehicle;
        assignment.parkingSlot = parkingSlot;
        assignment.validFrom = validFrom;
        assignment.validTo = validTo;
        assignment.status = ParkingAssignmentStatus.ACTIVE;
        assignment.approvedByUser = approvedByUser;
        return assignment;
    }

    public Long getAssignmentId() {
        return assignmentId;
    }

    public Vehicle getVehicle() {
        return vehicle;
    }

    public ParkingSlot getParkingSlot() {
        return parkingSlot;
    }

    public Instant getValidFrom() {
        return validFrom;
    }

    public Instant getValidTo() {
        return validTo;
    }

    public ParkingAssignmentStatus getStatus() {
        return status;
    }

    public User getApprovedByUser() {
        return approvedByUser;
    }

    public void end(Instant endedAt) {
        this.status = ParkingAssignmentStatus.ENDED;
        this.validTo = endedAt;
    }

    public void cancel() {
        this.status = ParkingAssignmentStatus.CANCELLED;
    }
}
