package com.learnova.controller;

import com.learnova.model.ProgressTracking;
import com.learnova.dto.CompleteTopicRequest;
import com.learnova.dto.ProgressUpdateRequest;
import com.learnova.service.ProgressService;
import com.learnova.service.ResourceAuthorizationService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import org.springframework.security.core.Authentication;

@RestController
@RequestMapping("/api/progress")
@SecurityRequirement(name = "bearerAuth")
public class ProgressController {

    private final ProgressService progressService;
    private final ResourceAuthorizationService authorizationService;

    public ProgressController(ProgressService progressService, ResourceAuthorizationService authorizationService) {
        this.progressService = progressService;
        this.authorizationService = authorizationService;
    }

    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<ProgressTracking>> getProgress(@PathVariable Long studentId, Authentication authentication) {
        authorizationService.requireSelfOrAdmin(authentication, studentId);
        return ResponseEntity.ok(progressService.getStudentProgress(studentId));
    }

    @GetMapping("/student/{studentId}/overview")
    public ResponseEntity<java.util.Map<String, Object>> getOverview(
            @PathVariable Long studentId, Authentication authentication) {
        authorizationService.requireSelfOrAdmin(authentication, studentId);
        return ResponseEntity.ok(progressService.getStudentOverview(studentId));
    }

    @PostMapping("/student/{studentId}/complete-topic")
    public ResponseEntity<ProgressTracking> markTopicComplete(
            @PathVariable Long studentId,
            @Valid @RequestBody CompleteTopicRequest request,
            Authentication authentication) {
        authorizationService.requireSelfOrAdmin(authentication, studentId);
        return ResponseEntity.ok(progressService.markTopicComplete(studentId, request.subjectId()));
    }

    @PostMapping("/update")
    public ResponseEntity<ProgressTracking> updateProgress(
            @Valid @RequestBody ProgressUpdateRequest request, Authentication authentication) {
        authorizationService.requireSelfOrAdmin(authentication, request.studentId());
        return ResponseEntity.ok(progressService.updateProgress(
                request.studentId(), request.subjectId(), request.topicsCompleted()));
    }
}
