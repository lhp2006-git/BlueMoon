package com.bluemoon.feedback.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateFeedbackReplyRequest(
        @NotBlank(message = "Response content is required")
        String responseContent
) {
}
