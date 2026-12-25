package com.bluemoon.feedback.entity;

import com.bluemoon.common.entity.AuditableEntity;
import com.bluemoon.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "feedback_responses")
public class FeedbackResponse extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "response_id")
    private Long responseId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "feedback_id", nullable = false)
    private ResidentFeedback feedback;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "responded_by_user_id", nullable = false)
    private User respondedByUser;

    @Column(name = "response_content", nullable = false, columnDefinition = "TEXT")
    private String responseContent;

    protected FeedbackResponse() {
    }

    public static FeedbackResponse create(
            ResidentFeedback feedback,
            User respondedByUser,
            String responseContent
    ) {
        FeedbackResponse response = new FeedbackResponse();
        response.feedback = feedback;
        response.respondedByUser = respondedByUser;
        response.responseContent = responseContent;
        return response;
    }

    public Long getResponseId() {
        return responseId;
    }

    public ResidentFeedback getFeedback() {
        return feedback;
    }

    public User getRespondedByUser() {
        return respondedByUser;
    }

    public String getResponseContent() {
        return responseContent;
    }
}
