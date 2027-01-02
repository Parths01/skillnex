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
import org.springframework.security.access.AccessDeniedException;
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
    public ResponseEntity<Page<Exam>> getAll(Pageable pageable, Authentication authentication) {
        return ResponseEntity.ok(examsFor(authentication, null, pageable));
    }

    @PostMapping
    public ResponseEntity<Exam> create(@Valid @RequestBody CreateExamRequest request, Authentication authentication) {
        var user = authorizationService.currentUser(authentication);
        if (request.subjectId() != null) {
            authorizationService.requireSubjectStaff(authentication, request.subjectId());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(examService.createDraft(request, user.getId()));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Exam> update(@PathVariable Long id, @Valid @RequestBody CreateExamRequest request, Authentication authentication) {
        authorizationService.requireExamStaff(authentication, id);
        if (request.subjectId() != null) authorizationService.requireSubjectStaff(authentication, request.subjectId());
        return ResponseEntity.ok(examService.updateDraft(id, request));
    }

    @PostMapping("/{id}/publish")
    public ResponseEntity<Exam> publish(@PathVariable Long id, Authentication authentication) {
        authorizationService.requireExamStaff(authentication, id);
        return ResponseEntity.ok(examService.publish(id));
    }

    @PostMapping("/{id}/close")
    public ResponseEntity<Exam> close(@PathVariable Long id, Authentication authentication) {
        authorizationService.requireExamStaff(authentication, id);
        return ResponseEntity.ok(examService.close(id));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Exam> get(@PathVariable Long id, Authentication authentication) {
        Exam exam = examService.getById(id).orElseThrow(ResourceNotFoundException::new);
        requireExamReader(authentication, exam);
        return ResponseEntity.ok(exam);
    }

    @GetMapping("/{id}/questions")
    public ResponseEntity<Page<Map<String, Object>>> getQuestions(@PathVariable Long id, Pageable pageable, Authentication authentication) {
        Exam exam = examService.getById(id).orElseThrow(ResourceNotFoundException::new);
        requireExamReader(authentication, exam);
        if (hasRole(authentication, "STUDENT")) {
            examService.requireActiveAttemptForQuestions(id, authorizationService.currentUser(authentication).getId());
            return ResponseEntity.ok(examService.getQuestionsForExam(id, pageable));
        }
        return ResponseEntity.ok(examService.getStaffQuestionsForExam(id, pageable));
    }

    @GetMapping("/subject/{subjectId}")
    public ResponseEntity<Page<Exam>> getBySubject(@PathVariable Long subjectId, Pageable pageable, Authentication authentication) {
        authorizationService.requireSubjectReader(authentication, subjectId);
        return ResponseEntity.ok(examsFor(authentication, subjectId, pageable));
    }

    private Page<Exam> examsFor(Authentication auth, Long subjectId, Pageable pageable) {
        if (hasRole(auth, "ADMIN")) return subjectId == null ? examService.getAll(pageable) : examService.getBySubjectId(subjectId, pageable);
        Long id = authorizationService.currentUser(auth).getId();
        if (hasRole(auth, "TEACHER")) return examService.findTeacherVisible(id, subjectId, pageable);
        if (hasRole(auth, "STUDENT")) return examService.findStudentVisible(id, subjectId, pageable);
        throw new AccessDeniedException("Exam access denied");
    }

    private void requireExamReader(Authentication auth, Exam exam) {
        if (hasRole(auth, "STUDENT")) {
            if (exam.getStatus() == null || !List.of("active", "scheduled", "completed").contains(exam.getStatus())) throw new ResourceNotFoundException();
            if (exam.getSubjectId() != null) authorizationService.requireSubjectReader(auth, exam.getSubjectId());
        } else {
            authorizationService.requireExamStaff(auth, exam.getId());
        }
    }

    private boolean hasRole(Authentication auth, String role) {
        return auth != null && auth.getAuthorities().stream().anyMatch(a -> ("ROLE_" + role).equals(a.getAuthority()));
    }

    @GetMapping("/teacher/{teacherId}/results")
    public ResponseEntity<Page<Map<String, Object>>> getTeacherResults(
            @PathVariable Long teacherId, Authentication authentication, Pageable pageable) {
        if (!hasRole(authentication, "ADMIN") && !hasRole(authentication, "TEACHER")) throw new AccessDeniedException("Teacher results are staff only");
        authorizationService.requireSelfOrAdmin(authentication, teacherId);
        return ResponseEntity.ok(examService.getTeacherResults(teacherId, pageable));
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<ExamAttempt> start(@PathVariable Long id, Authentication authentication) {
        Exam exam = examService.getById(id).orElseThrow(ResourceNotFoundException::new);
        if (exam.getSubjectId() != null) authorizationService.requireSubjectReader(authentication, exam.getSubjectId());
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
