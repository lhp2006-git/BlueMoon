package com.bluemoon.facility.dto;

import com.bluemoon.facility.entity.BookingStatus;

import java.time.Instant;

public record FacilityBookingResponse(
        Long bookingId,
        Long facilityId,
        String facilityName,
        Long apartmentId,
        String apartmentCode,
        Long bookedByUserId,
        String bookedByName,
        Instant startTime,
        Instant endTime,
        Integer attendeeCount,
        BookingStatus status,
        String purpose,
        Long approvedByUserId,
        Instant approvedAt,
        Instant createdAt
) {
}
