package com.bluemoon.parcel.entity;

import com.bluemoon.apartment.entity.Apartment;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "parcels")
public class Parcel {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "parcel_id")
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "apartment_id", nullable = false)
    private Apartment apartment;
    @Column(name = "recipient_resident_id")
    private Long recipientResidentId;
    @Column(length = 80)
    private String carrier;
    @Column(name = "tracking_code", length = 100)
    private String trackingCode;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ParcelStatus status;
    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;
    @Column(name = "received_by", nullable = false)
    private Long receivedBy;
    @Column(name = "handed_over_at")
    private Instant handedOverAt;
    @Column(name = "handed_over_by")
    private Long handedOverBy;

    protected Parcel() {}

    public Parcel(Apartment apartment, Long recipientResidentId, String carrier, String trackingCode,
                  Long actor, Instant now) {
        this.apartment = apartment;
        this.recipientResidentId = recipientResidentId;
        this.carrier = carrier;
        this.trackingCode = trackingCode;
        this.status = ParcelStatus.RECEIVED;
        this.receivedAt = now;
        this.receivedBy = actor;
    }

    public void transition(ParcelStatus next, Long actor, Instant now) {
        if (!status.canTransitionTo(next)) throw new IllegalStateException("Invalid parcel transition");
        status = next;
        if (next == ParcelStatus.HANDED_OVER) {
            handedOverAt = now;
            handedOverBy = actor;
        }
    }

    public Long getId() { return id; }
    public Apartment getApartment() { return apartment; }
    public Long getRecipientResidentId() { return recipientResidentId; }
    public String getCarrier() { return carrier; }
    public String getTrackingCode() { return trackingCode; }
    public ParcelStatus getStatus() { return status; }
    public Instant getReceivedAt() { return receivedAt; }
    public Long getReceivedBy() { return receivedBy; }
    public Instant getHandedOverAt() { return handedOverAt; }
    public Long getHandedOverBy() { return handedOverBy; }
}
