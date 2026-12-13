package com.learnova.controller;

import com.learnova.dto.ProctoringLogRequest;
import com.learnova.dto.TerminateExamRequest;
import com.learnova.model.ProctoringLog;
import com.learnova.service.ProctoringService;
import com.learnova.service.ResourceAuthorizationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;

@RestController
@RequestMapping("/api/proctor")
@SecurityRequirement(name = "bearerAuth")
public class ProctoringController {
    private final ProctoringService proctoringService;
    private final ResourceAuthorizationService authorizationService;
    public ProctoringController(
            ProctoringService proctoringService, ResourceAuthorizationService authorizationService) {
        this.proctoringService = proctoringService;
        this.authorizationService = authorizationService;
    }

    @PostMapping("/log")
    public ResponseEntity<ProctoringLog> log(
            @Valid @RequestBody ProctoringLogRequest request, Authentication authentication) {
        var attempt = authorizationService.requireAttemptOwner(authentication, request.getExamAttemptId());
        request.setStudentId(attempt.getStudentId());
        return ResponseEntity.status(HttpStatus.CREATED).body(proctoringService.logViolation(request));
    }

    @PostMapping("/terminate")
    public ResponseEntity<Void> terminate(
            @Valid @RequestBody TerminateExamRequest request, Authentication authentication) {
        authorizationService.requireAttemptOwner(authentication, request.attemptId());
        proctoringService.terminateExam(request.attemptId(), request.reason());
        return ResponseEntity.ok().build();
    }

    @GetMapping("/logs/{attemptId}")
    public ResponseEntity<List<ProctoringLog>> getLogs(
            @PathVariable Long attemptId, Authentication authentication) {
        authorizationService.requireAttemptOwnerOrExamStaff(authentication, attemptId);
        return ResponseEntity.ok(proctoringService.getLogsForAttempt(attemptId));
    }
}
