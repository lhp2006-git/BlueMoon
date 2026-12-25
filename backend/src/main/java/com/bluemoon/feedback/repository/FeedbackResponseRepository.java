package com.bluemoon.feedback.repository;

import com.bluemoon.feedback.entity.FeedbackResponse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FeedbackResponseRepository extends JpaRepository<FeedbackResponse, Long> {

    List<FeedbackResponse> findByFeedbackFeedbackIdOrderByCreatedAtAsc(Long feedbackId);
}
