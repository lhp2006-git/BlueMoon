package com.bluemoon.feedback.dto;

import com.bluemoon.feedback.entity.SurveyStatus;

import java.time.Instant;

public record SurveyDto(
        Long surveyId,
        Long buildingId,
        String title,
        String description,
        Instant startAt,
        Instant endAt,
        SurveyStatus status,
        Long createdByUserId,
        Instant createdAt
) {
}
