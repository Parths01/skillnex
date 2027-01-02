package com.learnova.controller;

import com.learnova.dto.AcademicAnswerFeedbackRequest;
import com.learnova.dto.AcademicAnswerFeedbackResponse;
import com.learnova.service.AcademicAnswerFeedbackService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@RequestMapping("/api/ai/feedback")
@SecurityRequirement(name = "bearerAuth")
public class AcademicAnswerFeedbackController {
    private final AcademicAnswerFeedbackService feedback;

    public AcademicAnswerFeedbackController(AcademicAnswerFeedbackService feedback) {
        this.feedback = feedback;
    }

    @PostMapping
    public AcademicAnswerFeedbackResponse record(@Valid @RequestBody AcademicAnswerFeedbackRequest request,
                                                   Authentication authentication) {
        return feedback.record(request, authentication);
    }
}
