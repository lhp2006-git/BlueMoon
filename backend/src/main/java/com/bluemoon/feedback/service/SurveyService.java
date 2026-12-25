package com.bluemoon.feedback.service;

import com.bluemoon.building.entity.Building;
import com.bluemoon.building.repository.BuildingRepository;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.common.exception.ResourceNotFoundException;
import com.bluemoon.feedback.dto.CreateSurveyRequest;
import com.bluemoon.feedback.dto.SubmitSurveyResponseRequest;
import com.bluemoon.feedback.dto.SurveyDto;
import com.bluemoon.feedback.dto.SurveyResponseDto;
import com.bluemoon.feedback.entity.Survey;
import com.bluemoon.feedback.entity.SurveyResponse;
import com.bluemoon.feedback.entity.SurveyStatus;
import com.bluemoon.feedback.repository.SurveyRepository;
import com.bluemoon.feedback.repository.SurveyResponseRepository;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import com.bluemoon.security.AccessControlService;
import com.bluemoon.common.exception.ForbiddenException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
public class SurveyService {

    private final SurveyRepository surveyRepository;
    private final SurveyResponseRepository surveyResponseRepository;
    private final BuildingRepository buildingRepository;
    private final UserRepository userRepository;
    private final AccessControlService access;

    public SurveyService(
            SurveyRepository surveyRepository,
            SurveyResponseRepository surveyResponseRepository,
            BuildingRepository buildingRepository,
            UserRepository userRepository, AccessControlService access
    ) {
        this.surveyRepository = surveyRepository;
        this.surveyResponseRepository = surveyResponseRepository;
        this.buildingRepository = buildingRepository;
        this.userRepository = userRepository;
        this.access = access;
    }

    @Transactional
    public SurveyDto createSurvey(CreateSurveyRequest request, String creatorEmail) {
        if (!request.endAt().isAfter(request.startAt())) {
            throw new BadRequestException("endAt must be after startAt");
        }
        User creator = findUserByEmail(creatorEmail);
        if (request.buildingId() == null) {
            if (!access.isAdmin(creator.getUserId())) throw new ForbiddenException("Global surveys require administrator access");
        } else access.requireBuildingManagerAccess(creator.getUserId(), request.buildingId());
        Building building = null;
        if (request.buildingId() != null) {
            building = buildingRepository.findById(request.buildingId())
                    .orElseThrow(() -> new ResourceNotFoundException("Building not found: " + request.buildingId()));
        }

        Survey survey = Survey.create(
                building,
                request.title().trim(),
                request.description() != null ? request.description().trim() : null,
                request.startAt(),
                request.endAt(),
                request.status() != null ? request.status() : SurveyStatus.OPEN,
                creator
        );
        return toDto(surveyRepository.save(survey));
    }

    @Transactional(readOnly = true)
    public List<SurveyDto> listAvailableSurveys(String email) {
        User user = findUserByEmail(email);
        Instant now = Instant.now();
        return surveyRepository.findByStatusOrderByStartAtDesc(SurveyStatus.OPEN)
                .stream()
                .filter(s -> !now.isBefore(s.getStartAt()) && !now.isAfter(s.getEndAt()))
                .filter(s -> canView(user, s))
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public SurveyDto getSurveyById(Long surveyId, String email) {
        Survey survey = surveyRepository.findById(surveyId)
                .orElseThrow(() -> new ResourceNotFoundException("Survey not found: " + surveyId));
        requireView(findUserByEmail(email), survey);
        return toDto(survey);
    }

    @Transactional
    public SurveyResponseDto submitResponse(Long surveyId, SubmitSurveyResponseRequest request, String userEmail) {
        Survey survey = surveyRepository.findById(surveyId)
                .orElseThrow(() -> new ResourceNotFoundException("Survey not found: " + surveyId));
        User user = findUserByEmail(userEmail);
        requireView(user, survey);

        Instant now = Instant.now();
        if (survey.getStatus() != SurveyStatus.OPEN || now.isBefore(survey.getStartAt()) || now.isAfter(survey.getEndAt())) {
            throw new BadRequestException("Survey is not currently open for responses");
        }

        if (surveyResponseRepository.existsBySurveySurveyIdAndSubmittedByUserUserId(surveyId, user.getUserId())) {
            throw new ConflictException("You have already submitted a response to this survey");
        }

        SurveyResponse response = SurveyResponse.create(survey, user, request.answerPayload().trim());
        return toResponseDto(surveyResponseRepository.save(response));
    }

    @Transactional(readOnly = true)
    public List<SurveyResponseDto> getSurveyResults(Long surveyId, String email) {
        Survey survey = surveyRepository.findById(surveyId).orElseThrow(() -> new ResourceNotFoundException("Survey not found: " + surveyId));
        User user = findUserByEmail(email);
        if (survey.getBuilding() == null) {
            if (!access.isAdmin(user.getUserId())) throw new ForbiddenException("Administrator access required");
        } else access.requireBuildingManagerAccess(user.getUserId(), survey.getBuilding().getBuildingId());
        return surveyResponseRepository.findBySurveySurveyIdOrderBySubmittedAtDesc(surveyId)
                .stream()
                .map(this::toResponseDto)
                .toList();
    }

    private void requireView(User user, Survey survey) {
        if (survey.getBuilding() != null) access.requireBuildingVisibility(user.getUserId(), survey.getBuilding().getBuildingId());
    }

    private boolean canView(User user, Survey survey) {
        try { requireView(user, survey); return true; }
        catch (ForbiddenException ex) { return false; }
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }

    private SurveyDto toDto(Survey survey) {
        return new SurveyDto(
                survey.getSurveyId(),
                survey.getBuilding() != null ? survey.getBuilding().getBuildingId() : null,
                survey.getTitle(),
                survey.getDescription(),
                survey.getStartAt(),
                survey.getEndAt(),
                survey.getStatus(),
                survey.getCreatedByUser().getUserId(),
                survey.getCreatedAt()
        );
    }

    private SurveyResponseDto toResponseDto(SurveyResponse response) {
        return new SurveyResponseDto(
                response.getSurveyResponseId(),
                response.getSurvey().getSurveyId(),
                response.getSubmittedByUser().getUserId(),
                response.getAnswerPayload(),
                response.getSubmittedAt()
        );
    }
}
