package com.bluemoon.feedback.repository;

import com.bluemoon.feedback.entity.FeedbackStatus;
import com.bluemoon.feedback.entity.ResidentFeedback;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ResidentFeedbackRepository extends JpaRepository<ResidentFeedback, Long> {

    List<ResidentFeedback> findBySubmittedByUserUserIdOrderByCreatedAtDesc(Long userId);

    List<ResidentFeedback> findByStatusOrderByCreatedAtDesc(FeedbackStatus status);

    List<ResidentFeedback> findAllByOrderByCreatedAtDesc();
}
