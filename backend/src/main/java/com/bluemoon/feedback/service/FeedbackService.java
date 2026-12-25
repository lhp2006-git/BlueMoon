package com.bluemoon.feedback.service;

import com.bluemoon.apartment.entity.Apartment;
import com.bluemoon.apartment.repository.ApartmentRepository;
import com.bluemoon.common.exception.ForbiddenException;
import com.bluemoon.common.exception.ResourceNotFoundException;
import com.bluemoon.feedback.dto.CreateFeedbackReplyRequest;
import com.bluemoon.feedback.dto.CreateFeedbackRequest;
import com.bluemoon.feedback.dto.FeedbackReplyDto;
import com.bluemoon.feedback.dto.FeedbackResponseDto;
import com.bluemoon.feedback.entity.FeedbackResponse;
import com.bluemoon.feedback.entity.FeedbackStatus;
import com.bluemoon.feedback.entity.ResidentFeedback;
import com.bluemoon.feedback.repository.FeedbackResponseRepository;
import com.bluemoon.feedback.repository.ResidentFeedbackRepository;
import com.bluemoon.user.entity.User;
import com.bluemoon.user.repository.UserRepository;
import com.bluemoon.security.AccessControlService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FeedbackService {

    private final ResidentFeedbackRepository feedbackRepository;
    private final FeedbackResponseRepository responseRepository;
    private final UserRepository userRepository;
    private final ApartmentRepository apartmentRepository;
    private final AccessControlService access;

    public FeedbackService(
            ResidentFeedbackRepository feedbackRepository,
            FeedbackResponseRepository responseRepository,
            UserRepository userRepository,
            ApartmentRepository apartmentRepository, AccessControlService access
    ) {
        this.feedbackRepository = feedbackRepository;
        this.responseRepository = responseRepository;
        this.userRepository = userRepository;
        this.apartmentRepository = apartmentRepository;
        this.access = access;
    }

    @Transactional
    public FeedbackResponseDto submitFeedback(CreateFeedbackRequest request, String userEmail) {
        User user = findUserByEmail(userEmail);
        Apartment apartment = null;
        if (request.apartmentId() != null) {
            access.requireApartmentAccess(user.getUserId(), request.apartmentId());
            apartment = apartmentRepository.findById(request.apartmentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Apartment not found: " + request.apartmentId()));
        }

        ResidentFeedback feedback = ResidentFeedback.create(
                user,
                apartment,
                request.category(),
                request.subject().trim(),
                request.content().trim()
        );
        return toDto(feedbackRepository.save(feedback));
    }

    @Transactional(readOnly = true)
    public List<FeedbackResponseDto> listMyFeedback(String userEmail) {
        User user = findUserByEmail(userEmail);
        return feedbackRepository.findBySubmittedByUserUserIdOrderByCreatedAtDesc(user.getUserId())
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<FeedbackResponseDto> listAllFeedback(FeedbackStatus status, String email) {
        User actor = findUserByEmail(email);
        List<ResidentFeedback> list = (status != null)
                ? feedbackRepository.findByStatusOrderByCreatedAtDesc(status)
                : feedbackRepository.findAllByOrderByCreatedAtDesc();
        return list.stream().filter(f -> canViewStaff(actor, f)).map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public FeedbackResponseDto getFeedbackById(Long feedbackId, String userEmail, boolean isStaff) {
        ResidentFeedback feedback = feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback not found: " + feedbackId));
        if (!isStaff) {
            User user = findUserByEmail(userEmail);
            if (!feedback.getSubmittedByUser().getUserId().equals(user.getUserId())) {
                throw new ForbiddenException("You do not have permission to view this feedback");
            }
        } else {
            requireStaffScope(findUserByEmail(userEmail), feedback);
        }
        return toDto(feedback);
    }

    @Transactional
    public FeedbackReplyDto addReply(Long feedbackId, CreateFeedbackReplyRequest request, String staffEmail) {
        ResidentFeedback feedback = feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback not found: " + feedbackId));
        User staff = findUserByEmail(staffEmail);
        requireStaffScope(staff, feedback);

        FeedbackResponse reply = FeedbackResponse.create(feedback, staff, request.responseContent().trim());
        FeedbackResponse saved = responseRepository.save(reply);
        if (feedback.getStatus() == FeedbackStatus.OPEN) {
            feedback.setStatus(FeedbackStatus.IN_REVIEW);
            feedbackRepository.save(feedback);
        }
        return toReplyDto(saved);
    }

    @Transactional
    public FeedbackResponseDto updateStatus(Long feedbackId, FeedbackStatus status, String staffEmail) {
        ResidentFeedback feedback = feedbackRepository.findById(feedbackId)
                .orElseThrow(() -> new ResourceNotFoundException("Feedback not found: " + feedbackId));
        requireStaffScope(findUserByEmail(staffEmail), feedback);
        feedback.setStatus(status);
        return toDto(feedbackRepository.save(feedback));
    }

    private boolean canViewStaff(User actor, ResidentFeedback feedback) {
        try { requireStaffScope(actor, feedback); return true; }
        catch (ForbiddenException ex) { return false; }
    }

    private void requireStaffScope(User actor, ResidentFeedback feedback) {
        if (feedback.getApartment() == null) {
            if (!access.isAdmin(actor.getUserId())) throw new ForbiddenException("Administrator access required for global feedback");
        } else access.requireBuildingAccess(actor.getUserId(), feedback.getApartment().getBuilding().getBuildingId());
    }

    private User findUserByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + email));
    }

    private FeedbackResponseDto toDto(ResidentFeedback feedback) {
        List<FeedbackReplyDto> replies = responseRepository
                .findByFeedbackFeedbackIdOrderByCreatedAtAsc(feedback.getFeedbackId())
                .stream()
                .map(this::toReplyDto)
                .toList();

        return new FeedbackResponseDto(
                feedback.getFeedbackId(),
                feedback.getSubmittedByUser().getUserId(),
                feedback.getSubmittedByUser().getFullName(),
                feedback.getApartment() != null ? feedback.getApartment().getApartmentId() : null,
                feedback.getCategory(),
                feedback.getSubject(),
                feedback.getContent(),
                feedback.getStatus(),
                feedback.getCreatedAt(),
                replies
        );
    }

    private FeedbackReplyDto toReplyDto(FeedbackResponse reply) {
        return new FeedbackReplyDto(
                reply.getResponseId(),
                reply.getRespondedByUser().getUserId(),
                reply.getRespondedByUser().getFullName(),
                reply.getResponseContent(),
                reply.getCreatedAt()
        );
    }
}
