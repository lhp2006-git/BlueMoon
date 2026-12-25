package com.bluemoon.feedback.service;

import com.bluemoon.building.repository.BuildingRepository;
import com.bluemoon.common.exception.BadRequestException;
import com.bluemoon.common.exception.ConflictException;
import com.bluemoon.feedback.dto.SubmitSurveyResponseRequest;
import com.bluemoon.feedback.dto.SurveyResponseDto;
import com.bluemoon.feedback.entity.Survey;
import com.bluemoon.feedback.entity.SurveyResponse;
import com.bluemoon.feedback.entity.SurveyStatus;
import com.bluemoon.feedback.repository.SurveyRepository;
import com.bluemoon.feedback.repository.SurveyResponseRepository;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SurveyServiceTest {

    @Mock
    private SurveyRepository surveyRepository;
    @Mock
    private SurveyResponseRepository surveyResponseRepository;
    @Mock
    private BuildingRepository buildingRepository;
    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private SurveyService surveyService;

    @Test
    void submitResponse_closedSurvey_throwsBadRequest() {
        Survey survey = mock(Survey.class);
        when(survey.getStatus()).thenReturn(SurveyStatus.CLOSED);
        User user = mock(User.class);

        when(surveyRepository.findById(1L)).thenReturn(Optional.of(survey));
        when(userRepository.findByEmailIgnoreCase("resident@bluemoon.vn")).thenReturn(Optional.of(user));

        assertThatThrownBy(() -> surveyService.submitResponse(1L, new SubmitSurveyResponseRequest("Hài lòng"), "resident@bluemoon.vn"))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void submitResponse_duplicate_throwsConflict() {
        Survey survey = mock(Survey.class);
        when(survey.getStatus()).thenReturn(SurveyStatus.OPEN);
        when(survey.getStartAt()).thenReturn(Instant.now().minus(1, ChronoUnit.DAYS));
        when(survey.getEndAt()).thenReturn(Instant.now().plus(1, ChronoUnit.DAYS));
        User user = mock(User.class);
        when(user.getUserId()).thenReturn(5L);

        when(surveyRepository.findById(1L)).thenReturn(Optional.of(survey));
        when(userRepository.findByEmailIgnoreCase("resident@bluemoon.vn")).thenReturn(Optional.of(user));
        when(surveyResponseRepository.existsBySurveySurveyIdAndSubmittedByUserUserId(1L, 5L)).thenReturn(true);

        assertThatThrownBy(() -> surveyService.submitResponse(1L, new SubmitSurveyResponseRequest("Hài lòng"), "resident@bluemoon.vn"))
                .isInstanceOf(ConflictException.class);
    }

    @Test
    void submitResponse_valid_savesResponse() {
        Survey survey = mock(Survey.class);
        when(survey.getSurveyId()).thenReturn(1L);
        when(survey.getStatus()).thenReturn(SurveyStatus.OPEN);
        when(survey.getStartAt()).thenReturn(Instant.now().minus(1, ChronoUnit.DAYS));
        when(survey.getEndAt()).thenReturn(Instant.now().plus(1, ChronoUnit.DAYS));
        User user = mock(User.class);
        when(user.getUserId()).thenReturn(5L);

        when(surveyRepository.findById(1L)).thenReturn(Optional.of(survey));
        when(userRepository.findByEmailIgnoreCase("resident@bluemoon.vn")).thenReturn(Optional.of(user));
        when(surveyResponseRepository.existsBySurveySurveyIdAndSubmittedByUserUserId(1L, 5L)).thenReturn(false);
        when(surveyResponseRepository.save(any(SurveyResponse.class))).thenAnswer(inv -> inv.getArgument(0));

        SurveyResponseDto res = surveyService.submitResponse(1L, new SubmitSurveyResponseRequest("Rất tốt"), "resident@bluemoon.vn");
        assertThat(res.answerPayload()).isEqualTo("Rất tốt");
    }
}
