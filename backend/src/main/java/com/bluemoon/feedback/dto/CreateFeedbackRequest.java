package com.bluemoon.feedback.dto;

import com.bluemoon.feedback.entity.FeedbackCategory;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateFeedbackRequest(
        Long apartmentId,
        @NotNull(message = "Category is required")
        FeedbackCategory category,
        @NotBlank(message = "Subject is required")
        @Size(max = 200, message = "Subject must not exceed 200 characters")
        String subject,
        @NotBlank(message = "Content is required")
        String content
) {
}
