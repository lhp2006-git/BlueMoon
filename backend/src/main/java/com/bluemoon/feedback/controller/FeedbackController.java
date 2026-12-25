package com.bluemoon.feedback.controller;

import com.bluemoon.common.api.ApiResponse;
import com.bluemoon.feedback.dto.CreateFeedbackReplyRequest;
import com.bluemoon.feedback.dto.CreateFeedbackRequest;
import com.bluemoon.feedback.dto.FeedbackReplyDto;
import com.bluemoon.feedback.dto.FeedbackResponseDto;
import com.bluemoon.feedback.entity.FeedbackStatus;
import com.bluemoon.feedback.service.FeedbackService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/feedback")
public class FeedbackController {

    private final FeedbackService feedbackService;

    public FeedbackController(FeedbackService feedbackService) {
        this.feedbackService = feedbackService;
    }

    @PostMapping
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<FeedbackResponseDto>> submitFeedback(
            @Valid @RequestBody CreateFeedbackRequest request,
            Authentication authentication
    ) {
        FeedbackResponseDto response = feedbackService.submitFeedback(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Feedback submitted successfully", response));
    }

    @GetMapping("/my")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<FeedbackResponseDto>>> listMyFeedback(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok(feedbackService.listMyFeedback(authentication.getName())));
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<List<FeedbackResponseDto>>> listAllFeedback(
            @RequestParam(required = false) FeedbackStatus status, Authentication authentication
    ) {
        return ResponseEntity.ok(ApiResponse.ok(feedbackService.listAllFeedback(status, authentication.getName())));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<FeedbackResponseDto>> getFeedbackById(
            @PathVariable Long id,
            Authentication authentication
    ) {
        boolean isStaff = authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN")
                        || a.getAuthority().equals("ROLE_MANAGER"));
        return ResponseEntity.ok(ApiResponse.ok(feedbackService.getFeedbackById(id, authentication.getName(), isStaff)));
    }

    @PostMapping("/{id}/responses")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<FeedbackReplyDto>> addReply(
            @PathVariable Long id,
            @Valid @RequestBody CreateFeedbackReplyRequest request,
            Authentication authentication
    ) {
        FeedbackReplyDto reply = feedbackService.addReply(id, request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Reply added successfully", reply));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<FeedbackResponseDto>> updateStatus(
            @PathVariable Long id,
            @RequestParam FeedbackStatus status, Authentication authentication
    ) {
        return ResponseEntity.ok(ApiResponse.ok("Feedback status updated", feedbackService.updateStatus(id, status, authentication.getName())));
    }
}
