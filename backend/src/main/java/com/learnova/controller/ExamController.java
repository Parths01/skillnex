package com.learnova.controller;

import com.learnova.dto.CreateExamRequest;
import com.learnova.dto.SubmitExamAttemptRequest;
import com.learnova.exception.ResourceNotFoundException;
import com.learnova.model.Exam;
import com.learnova.model.ExamAttempt;
import com.learnova.service.ExamService;
import com.learnova.service.ResourceAuthorizationService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/exams")
@SecurityRequirement(name = "bearerAuth")
public class ExamController {

    private final ExamService examService;
    private final ResourceAuthorizationService authorizationService;

    public ExamController(ExamService examService, ResourceAuthorizationService authorizationService) {
        this.examService = examService;
        this.authorizationService = authorizationService;
    }

    @GetMapping
    public ResponseEntity<Page<Exam>> getAll(Pageable pageable) {
        return ResponseEntity.ok(examService.getAll(pageable));
    }

    @PostMapping
    public ResponseEntity<Exam> create(@Valid @RequestBody CreateExamRequest request, Authentication authentication) {
        var user = authorizationService.currentUser(authentication);
        if (request.subjectId() != null) {
            authorizationService.requireSubjectStaff(authentication, request.subjectId());
        }
        Exam exam = Exam.builder()
                .subjectId(request.subjectId())
                .title(request.title())
                .description(request.description())
                .durationMinutes(request.durationMinutes())
                .totalMarks(request.totalMarks())
                .scheduledAt(request.scheduledAt())
                .isProctored(request.isProctored())
                .createdBy(user.getId())
                .status("active")
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(examService.create(exam));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Exam> get(@PathVariable Long id) {
        return examService.getById(id)
                .map(ResponseEntity::ok)
                .orElseThrow(ResourceNotFoundException::new);
    }

    @GetMapping("/{id}/questions")
    public ResponseEntity<Page<Map<String, Object>>> getQuestions(@PathVariable Long id, Pageable pageable) {
        return ResponseEntity.ok(examService.getQuestionsForExam(id, pageable));
    }

    @GetMapping("/subject/{subjectId}")
    public ResponseEntity<Page<Exam>> getBySubject(@PathVariable Long subjectId, Pageable pageable) {
        return ResponseEntity.ok(examService.getBySubjectId(subjectId, pageable));
    }

    @GetMapping("/teacher/{teacherId}/results")
    public ResponseEntity<Page<Map<String, Object>>> getTeacherResults(
            @PathVariable Long teacherId, Authentication authentication, Pageable pageable) {
        authorizationService.requireSelfOrAdmin(authentication, teacherId);
        return ResponseEntity.ok(examService.getTeacherResults(teacherId, pageable));
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<ExamAttempt> start(@PathVariable Long id, Authentication authentication) {
        examService.getById(id).orElseThrow(ResourceNotFoundException::new);
        Long studentId = authorizationService.currentUser(authentication).getId();
        return ResponseEntity.status(HttpStatus.CREATED).body(examService.startAttempt(id, studentId));
    }

    @PostMapping("/attempts/{attemptId}/submit")
    public ResponseEntity<?> submit(
            @PathVariable Long attemptId,
            @Valid @RequestBody SubmitExamAttemptRequest request,
            Authentication authentication) {
        authorizationService.requireAttemptOwner(authentication, attemptId);
        return examService.submitAttempt(attemptId, request.getAnswers())
                .map(ResponseEntity::ok)
                .orElseThrow(ResourceNotFoundException::new);
    }

    @GetMapping("/attempts/{attemptId}/result")
    public ResponseEntity<?> getResult(@PathVariable Long attemptId, Authentication authentication) {
        authorizationService.requireAttemptOwnerOrExamStaff(authentication, attemptId);
        return examService.getAttemptResult(attemptId)
                .map(ResponseEntity::ok)
                .orElseThrow(ResourceNotFoundException::new);
    }

    @GetMapping({"/attempts/student/{studentId}", "/student/{studentId}/attempts"})
    public ResponseEntity<Page<ExamAttempt>> getStudentAttempts(
            @PathVariable Long studentId, Authentication authentication, Pageable pageable) {
        authorizationService.requireSelfOrAdmin(authentication, studentId);
        return ResponseEntity.ok(examService.getStudentAttempts(studentId, pageable));
    }
}
