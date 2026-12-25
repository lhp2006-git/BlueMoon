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
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;

@Entity
@Table(
        name = "survey_responses",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_survey_responses__survey_user", columnNames = {"survey_id", "submitted_by_user_id"})
        }
)
public class SurveyResponse extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "survey_response_id")
    private Long surveyResponseId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "survey_id", nullable = false)
    private Survey survey;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submitted_by_user_id", nullable = false)
    private User submittedByUser;

    @Column(name = "answer_payload", nullable = false, columnDefinition = "TEXT")
    private String answerPayload;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt = Instant.now();

    protected SurveyResponse() {
    }

    public static SurveyResponse create(
            Survey survey,
            User submittedByUser,
            String answerPayload
    ) {
        SurveyResponse response = new SurveyResponse();
        response.survey = survey;
        response.submittedByUser = submittedByUser;
        response.answerPayload = answerPayload;
        response.submittedAt = Instant.now();
        return response;
    }

    public Long getSurveyResponseId() {
        return surveyResponseId;
    }

    public Survey getSurvey() {
        return survey;
    }

    public User getSubmittedByUser() {
        return submittedByUser;
    }

    public String getAnswerPayload() {
        return answerPayload;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }
}
