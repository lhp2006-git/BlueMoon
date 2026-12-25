package com.bluemoon.visitor.dto;

import com.bluemoon.visitor.entity.VisitorEventType;

import java.time.Instant;

public record VisitorCheckinResponse(
        Long checkinId,
        Long registrationId,
        VisitorEventType eventType,
        Long recordedByUserId,
        String recordedByName,
        Instant eventTime,
        String note
) {
}
