package com.bluemoon.feedback.entity;

import com.bluemoon.building.entity.Building;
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

import java.time.Instant;

@Entity
@Table(name = "surveys")
public class Survey extends AuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "survey_id")
    private Long surveyId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "building_id")
    private Building building;

    @Column(name = "title", nullable = false, length = 200)
    private String title;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "start_at", nullable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false)
    private Instant endAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private SurveyStatus status = SurveyStatus.DRAFT;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by_user_id", nullable = false)
    private User createdByUser;

    protected Survey() {
    }

    public static Survey create(
            Building building,
            String title,
            String description,
            Instant startAt,
            Instant endAt,
            SurveyStatus status,
            User createdByUser
    ) {
        Survey survey = new Survey();
        survey.building = building;
        survey.title = title;
        survey.description = description;
        survey.startAt = startAt;
        survey.endAt = endAt;
        survey.status = status != null ? status : SurveyStatus.OPEN;
        survey.createdByUser = createdByUser;
        return survey;
    }

    public Long getSurveyId() {
        return surveyId;
    }

    public Building getBuilding() {
        return building;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Instant getStartAt() {
        return startAt;
    }

    public Instant getEndAt() {
        return endAt;
    }

    public SurveyStatus getStatus() {
        return status;
    }

    public User getCreatedByUser() {
        return createdByUser;
    }
}
