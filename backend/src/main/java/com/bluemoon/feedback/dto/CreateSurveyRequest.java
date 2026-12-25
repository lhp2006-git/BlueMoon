package com.bluemoon.feedback.dto;

import com.bluemoon.feedback.entity.SurveyStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;

public record CreateSurveyRequest(
        Long buildingId,
        @NotBlank(message = "Title is required")
        @Size(max = 200, message = "Title must not exceed 200 characters")
        String title,
        String description,
        @NotNull(message = "Start time is required")
        Instant startAt,
        @NotNull(message = "End time is required")
        Instant endAt,
        SurveyStatus status
) {
}
