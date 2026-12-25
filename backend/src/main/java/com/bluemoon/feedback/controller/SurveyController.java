package com.bluemoon.feedback.controller;

import com.bluemoon.common.api.ApiResponse;
import com.bluemoon.feedback.dto.CreateSurveyRequest;
import com.bluemoon.feedback.dto.SubmitSurveyResponseRequest;
import com.bluemoon.feedback.dto.SurveyDto;
import com.bluemoon.feedback.dto.SurveyResponseDto;
import com.bluemoon.feedback.service.SurveyService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/surveys")
public class SurveyController {

    private final SurveyService surveyService;

    public SurveyController(SurveyService surveyService) {
        this.surveyService = surveyService;
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<SurveyDto>> createSurvey(
            @Valid @RequestBody CreateSurveyRequest request,
            Authentication authentication
    ) {
        SurveyDto created = surveyService.createSurvey(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Survey created successfully", created));
    }

    @GetMapping("/available")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<SurveyDto>>> listAvailableSurveys(Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok(surveyService.listAvailableSurveys(authentication.getName())));
    }

    @GetMapping("/{id}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<SurveyDto>> getSurveyById(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok(surveyService.getSurveyById(id, authentication.getName())));
    }

    @PostMapping("/{id}/responses")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<SurveyResponseDto>> submitResponse(
            @PathVariable Long id,
            @Valid @RequestBody SubmitSurveyResponseRequest request,
            Authentication authentication
    ) {
        SurveyResponseDto saved = surveyService.submitResponse(id, request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Survey response submitted", saved));
    }

    @GetMapping("/{id}/results")
    @PreAuthorize("hasAnyRole('ADMIN', 'MANAGER')")
    public ResponseEntity<ApiResponse<List<SurveyResponseDto>>> getSurveyResults(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(ApiResponse.ok(surveyService.getSurveyResults(id, authentication.getName())));
    }
}
