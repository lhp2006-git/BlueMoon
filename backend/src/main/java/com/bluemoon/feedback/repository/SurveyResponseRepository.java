package com.bluemoon.feedback.repository;

import com.bluemoon.feedback.entity.SurveyResponse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SurveyResponseRepository extends JpaRepository<SurveyResponse, Long> {

    boolean existsBySurveySurveyIdAndSubmittedByUserUserId(Long surveyId, Long userId);

    List<SurveyResponse> findBySurveySurveyIdOrderBySubmittedAtDesc(Long surveyId);
}
