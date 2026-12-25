package com.bluemoon.feedback.dto;

import java.time.Instant;

public record SurveyResponseDto(
        Long surveyResponseId,
        Long surveyId,
        Long submittedByUserId,
        String answerPayload,
        Instant submittedAt
) {
}
