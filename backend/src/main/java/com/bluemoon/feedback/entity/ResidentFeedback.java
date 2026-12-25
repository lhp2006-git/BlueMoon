package com.bluemoon.feedback.entity;

import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.common.entity.AuditableEntity;
import com.bluemoon.user.entity.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "resident_feedback")
public class ResidentFeedback extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "feedback_id")
    private Long feedbackId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "submitted_by_user_id", nullable = false)
    private User submittedByUser;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "apartment_id")
    private Apartment apartment;

    @Enumerated(EnumType.STRING)
    @Column(name = "category", nullable = false, length = 30)
    private FeedbackCategory category;

    @Column(name = "subject", nullable = false, length = 200)
    private String subject;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private FeedbackStatus status = FeedbackStatus.OPEN;

    protected ResidentFeedback() {
    }

    public static ResidentFeedback create(
            User submittedByUser,
            Apartment apartment,
            FeedbackCategory category,
            String subject,
            String content
    ) {
        ResidentFeedback feedback = new ResidentFeedback();
        feedback.submittedByUser = submittedByUser;
        feedback.apartment = apartment;
        feedback.category = category;
        feedback.subject = subject;
        feedback.content = content;
        feedback.status = FeedbackStatus.OPEN;
        return feedback;
    }

    public Long getFeedbackId() {
        return feedbackId;
    }

    public User getSubmittedByUser() {
        return submittedByUser;
    }

    public Apartment getApartment() {
        return apartment;
    }

    public FeedbackCategory getCategory() {
        return category;
    }

    public String getSubject() {
        return subject;
    }

    public String getContent() {
        return content;
    }

    public FeedbackStatus getStatus() {
        return status;
    }

    public void setStatus(FeedbackStatus status) {
        this.status = status;
    }
}
