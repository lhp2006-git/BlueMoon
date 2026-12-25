package com.bluemoon.feedback.repository;

import com.bluemoon.feedback.entity.Survey;
import com.bluemoon.feedback.entity.SurveyStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SurveyRepository extends JpaRepository<Survey, Long> {

    List<Survey> findByStatusOrderByStartAtDesc(SurveyStatus status);

    List<Survey> findAllByOrderByCreatedAtDesc();
}
