package com.bluemoon.feedback.dto;

import java.time.Instant;

public record FeedbackReplyDto(
        Long responseId,
        Long respondedByUserId,
        String respondedByName,
        String responseContent,
        Instant createdAt
) {
}
