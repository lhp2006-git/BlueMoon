package com.bluemoon.parcel.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "parcel_events")
public class ParcelEvent {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "event_id")
    private Long id;
    @Column(name = "parcel_id", nullable = false, updatable = false)
    private Long parcelId;
    @Column(name = "event_type", nullable = false, length = 30, updatable = false)
    private String eventType;
    @Column(name = "actor_user_id", nullable = false, updatable = false)
    private Long actorUserId;
    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;
    @Enumerated(EnumType.STRING)
    @Column(name = "reason_code", length = 30, updatable = false)
    private ParcelReason reason;

    protected ParcelEvent() {}

    public ParcelEvent(Long parcelId, String eventType, Long actorUserId, Instant occurredAt, ParcelReason reason) {
        this.parcelId = parcelId;
        this.eventType = eventType;
        this.actorUserId = actorUserId;
        this.occurredAt = occurredAt;
        this.reason = reason;
    }

    public Long getId() { return id; }
    public String getEventType() { return eventType; }
    public Long getActorUserId() { return actorUserId; }
    public Instant getOccurredAt() { return occurredAt; }
    public ParcelReason getReason() { return reason; }
}
