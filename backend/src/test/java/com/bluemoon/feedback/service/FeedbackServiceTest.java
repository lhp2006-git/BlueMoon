package com.bluemoon.feedback.service;

import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.common.exception.ForbiddenException;
import com.bluemoon.feedback.dto.CreateFeedbackRequest;
import com.bluemoon.feedback.dto.FeedbackResponseDto;
import com.bluemoon.feedback.entity.FeedbackCategory;
import com.bluemoon.feedback.entity.FeedbackStatus;
import com.bluemoon.feedback.entity.ResidentFeedback;
import com.bluemoon.feedback.repository.FeedbackResponseRepository;
import com.bluemoon.feedback.repository.ResidentFeedbackRepository;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class FeedbackServiceTest {

    @Mock
    private ResidentFeedbackRepository feedbackRepository;
    @Mock
    private FeedbackResponseRepository responseRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ApartmentRepository apartmentRepository;

    @InjectMocks
    private FeedbackService feedbackService;

    @Test
    void submitFeedback_valid_savesWithOpenStatus() {
        User user = mock(User.class);
        when(user.getUserId()).thenReturn(1L);
        when(user.getFullName()).thenReturn("Resident A");
        when(userRepository.findByEmailIgnoreCase("resident@bluemoon.vn")).thenReturn(Optional.of(user));
        when(feedbackRepository.save(any(ResidentFeedback.class))).thenAnswer(inv -> inv.getArgument(0));
        when(responseRepository.findByFeedbackFeedbackIdOrderByCreatedAtAsc(any())).thenReturn(List.of());

        CreateFeedbackRequest req = new CreateFeedbackRequest(null, FeedbackCategory.SECURITY, "Đèn hành lang", "Hỏng đèn tầng 5");
        FeedbackResponseDto res = feedbackService.submitFeedback(req, "resident@bluemoon.vn");

        assertThat(res.status()).isEqualTo(FeedbackStatus.OPEN);
        assertThat(res.subject()).isEqualTo("Đèn hành lang");
    }

    @Test
    void getFeedbackById_otherResident_throwsForbidden() {
        User owner = mock(User.class);
        when(owner.getUserId()).thenReturn(1L);
        User other = mock(User.class);
        when(other.getUserId()).thenReturn(2L);

        ResidentFeedback feedback = mock(ResidentFeedback.class);
        when(feedback.getSubmittedByUser()).thenReturn(owner);

        when(feedbackRepository.findById(10L)).thenReturn(Optional.of(feedback));
        when(userRepository.findByEmailIgnoreCase("other@bluemoon.vn")).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> feedbackService.getFeedbackById(10L, "other@bluemoon.vn", false))
                .isInstanceOf(ForbiddenException.class);
    }
}
