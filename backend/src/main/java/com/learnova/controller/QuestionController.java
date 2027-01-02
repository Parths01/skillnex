package com.learnova.controller;

import com.learnova.dto.CreateQuestionRequest;
import com.learnova.exception.ResourceNotFoundException;
import com.learnova.model.Question;
import com.learnova.repository.QuestionRepository;
import com.learnova.service.ResourceAuthorizationService;
import com.learnova.service.AssessmentQuestionService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.server.ResponseStatusException;
import java.util.Locale;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/questions")
@SecurityRequirement(name = "bearerAuth")
public class QuestionController {

    private final QuestionRepository questionRepository;
    private final ResourceAuthorizationService authorizationService;

    private final AssessmentQuestionService questionService;

    public QuestionController(QuestionRepository questionRepository, ResourceAuthorizationService authorizationService,
                              AssessmentQuestionService questionService) {
        this.questionRepository = questionRepository;
        this.authorizationService = authorizationService;
        this.questionService = questionService;
    }

    @GetMapping
    public ResponseEntity<Page<Question>> getAll(Pageable pageable, Authentication authentication) {
        boolean admin = authentication.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        if (admin) return ResponseEntity.ok(questionRepository.findAll(pageable));
        return ResponseEntity.ok(questionRepository.findTeacherVisible(authorizationService.currentUser(authentication).getId(), pageable));
    }

    @GetMapping("/subject/{subjectId}/practice")
    public ResponseEntity<Page<Question>> getPractice(@PathVariable Long subjectId, Pageable pageable, Authentication authentication) {
        authorizationService.requireSubjectReader(authentication, subjectId);
        return ResponseEntity.ok(questionRepository.findBySubjectIdAndExamIdIsNullAndQuizIdIsNull(subjectId, pageable));
    }

    @GetMapping("/bank/{subjectId}")
    public ResponseEntity<Page<Question>> getPracticeBank(
            @PathVariable Long subjectId, Authentication authentication,
            @RequestParam(defaultValue = "0") Long topicId,
            @RequestParam(defaultValue = "") String difficulty,
            @RequestParam(defaultValue = "0") Integer marks,
            @RequestParam(defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        authorizationService.requireSubjectStaff(authentication, subjectId);
        if (topicId < -1 || !List.of("", "unrated", "easy", "medium", "hard").contains(difficulty)
                || marks < 0 || marks > 1000 || search.length() > 200 || page < 0 || page > 100000
                || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid practice bank filter");
        }
        String escaped = search.trim().toLowerCase(Locale.ROOT)
                .replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return ResponseEntity.ok(questionRepository.findPracticeBank(subjectId, topicId, difficulty, marks,
                "%" + escaped + "%", PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"))));
    }

    @PostMapping
    public ResponseEntity<Question> create(
            @Valid @RequestBody CreateQuestionRequest request, Authentication authentication) {
        if (request.examId() != null) {
            authorizationService.requireExamStaff(authentication, request.examId());
        }
        if (request.subjectId() != null) {
            authorizationService.requireSubjectStaff(authentication, request.subjectId());
        }
        if (request.quizId() != null) {
            authorizationService.requireQuizStaff(authentication, request.quizId());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(questionService.create(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Question> update(@PathVariable Long id, @Valid @RequestBody CreateQuestionRequest request, Authentication authentication) {
        authorizationService.requireQuestionStaff(authentication, id);
        return ResponseEntity.ok(questionService.update(id, request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Question> getById(@PathVariable Long id, Authentication authentication) {
        authorizationService.requireQuestionStaff(authentication, id);
        return questionRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElseThrow(ResourceNotFoundException::new);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication authentication) {
        authorizationService.requireQuestionStaff(authentication, id);
        questionService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
