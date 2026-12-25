package com.bluemoon.facility.dto;

import com.bluemoon.facility.entity.BookingStatus;

import java.time.Instant;

public record FacilityAvailabilitySlotResponse(
        Long bookingId,
        Instant startTime,
        Instant endTime,
        BookingStatus status
) {
}
