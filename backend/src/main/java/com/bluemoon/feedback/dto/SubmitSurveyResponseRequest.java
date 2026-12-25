package com.bluemoon.feedback.dto;

import jakarta.validation.constraints.NotBlank;

public record SubmitSurveyResponseRequest(
        @NotBlank(message = "Answer payload is required")
        String answerPayload
) {
}
