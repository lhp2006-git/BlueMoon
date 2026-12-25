package com.bluemoon.parcel.dto;

import com.bluemoon.parcel.entity.ParcelReason;
import com.bluemoon.parcel.entity.ParcelStatus;
import java.time.Instant;
import java.util.List;

public record ParcelResponse(
        Long id, Long apartmentId, String apartmentCode, Long buildingId,
        String carrier, String trackingCode, ParcelStatus status, Instant receivedAt,
        Instant handedOverAt, Long handedOverBy, List<Event> events
) {
    public record Event(String type, Instant occurredAt, Long actorUserId, ParcelReason reason) {}
}
