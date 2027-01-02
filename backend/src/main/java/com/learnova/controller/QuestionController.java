package com.learnova.controller;

import com.learnova.dto.CreateQuestionRequest;
import com.learnova.exception.ResourceNotFoundException;
import com.learnova.model.Question;
import com.learnova.repository.QuestionRepository;
import com.learnova.service.ResourceAuthorizationService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.data.domain.Page;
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

    public QuestionController(QuestionRepository questionRepository, ResourceAuthorizationService authorizationService) {
        this.questionRepository = questionRepository;
        this.authorizationService = authorizationService;
    }

    @GetMapping
    public ResponseEntity<Page<Question>> getAll(Pageable pageable) {
        return ResponseEntity.ok(questionRepository.findAll(pageable));
    }

    @GetMapping("/subject/{subjectId}/practice")
    public ResponseEntity<Page<Question>> getPractice(@PathVariable Long subjectId, Pageable pageable) {
        return ResponseEntity.ok(questionRepository.findBySubjectIdAndExamIdIsNullAndQuizIdIsNull(subjectId, pageable));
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
        Question question = new Question();
        question.setQuizId(request.quizId());
        question.setExamId(request.examId());
        question.setSubjectId(request.subjectId());
        question.setQuestionText(request.questionText());
        question.setOptionA(request.optionA());
        question.setOptionB(request.optionB());
        question.setOptionC(request.optionC());
        question.setOptionD(request.optionD());
        question.setCorrectOption(request.correctOption().toUpperCase(java.util.Locale.ROOT));
        question.setMarks(request.marks() == null ? 1 : request.marks());
        return ResponseEntity.status(HttpStatus.CREATED).body(questionRepository.save(question));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Question> getById(@PathVariable Long id) {
        return questionRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElseThrow(ResourceNotFoundException::new);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication authentication) {
        authorizationService.requireQuestionStaff(authentication, id);
        questionRepository.deleteById(id);
        return ResponseEntity.noContent().build();
    }
}
