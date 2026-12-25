package com.bluemoon.feedback.dto;

import com.bluemoon.feedback.entity.FeedbackCategory;
import com.bluemoon.feedback.entity.FeedbackStatus;

import java.time.Instant;
import java.util.List;

public record FeedbackResponseDto(
        Long feedbackId,
        Long submittedByUserId,
        String submittedByName,
        Long apartmentId,
        FeedbackCategory category,
        String subject,
        String content,
        FeedbackStatus status,
        Instant createdAt,
        List<FeedbackReplyDto> responses
) {
}
