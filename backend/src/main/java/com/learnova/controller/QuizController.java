package com.learnova.controller;

import com.learnova.dto.CreateQuizRequest;
import com.learnova.exception.ResourceNotFoundException;
import com.learnova.model.Question;
import com.learnova.model.Quiz;
import com.learnova.service.QuizService;
import com.learnova.service.ResourceAuthorizationService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/quizzes")
@SecurityRequirement(name = "bearerAuth")
public class QuizController {

    private final QuizService quizService;
    private final ResourceAuthorizationService authorizationService;

    public QuizController(QuizService quizService, ResourceAuthorizationService authorizationService) {
        this.quizService = quizService;
        this.authorizationService = authorizationService;
    }

    @PostMapping
    public ResponseEntity<Quiz> create(
            @Valid @RequestBody CreateQuizRequest request, Authentication authentication) {
        authorizationService.requireTopicStaff(authentication, request.topicId());
        var user = authorizationService.currentUser(authentication);
        Quiz quiz = Quiz.builder()
                .topicId(request.topicId())
                .title(request.title())
                .durationMinutes(request.durationMinutes())
                .totalMarks(request.totalMarks())
                .createdBy(user.getId())
                .isActive(request.isActive() == null || request.isActive())
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(quizService.create(quiz));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Quiz> get(@PathVariable Long id) {
        return quizService.getById(id)
                .map(ResponseEntity::ok)
                .orElseThrow(ResourceNotFoundException::new);
    }

    @GetMapping("/{id}/questions")
    public ResponseEntity<List<Map<String, Object>>> getQuestions(@PathVariable Long id) {
        if (quizService.getById(id).isEmpty()) {
            throw new ResourceNotFoundException();
        }
        List<Map<String, Object>> questions = quizService.getQuestionsForQuiz(id).stream()
                .map(this::questionResponse)
                .toList();
        return ResponseEntity.ok(questions);
    }

    @GetMapping("/topic/{topicId}")
    public ResponseEntity<List<Quiz>> getByTopic(@PathVariable Long topicId) {
        return ResponseEntity.ok(quizService.getByTopicId(topicId));
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<Map<String, Object>> submit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        if (quizService.getById(id).isEmpty()) {
            throw new ResourceNotFoundException();
        }
        Map<String, String> answers = new HashMap<>();
        if (body.containsKey("answers") && body.get("answers") instanceof Map) {
            Map<?, ?> raw = (Map<?, ?>) body.get("answers");
            for (Map.Entry<?, ?> e : raw.entrySet()) {
                answers.put(String.valueOf(e.getKey()), e.getValue() != null ? e.getValue().toString() : "");
            }
        } else {
            for (Map.Entry<String, Object> e : body.entrySet()) {
                answers.put(e.getKey(), e.getValue() != null ? e.getValue().toString() : "");
            }
        }
        return ResponseEntity.ok(quizService.submitQuiz(id, answers));
    }

    private Map<String, Object> questionResponse(Question question) {
        Map<String, Object> item = new HashMap<>();
        item.put("id", question.getId());
        item.put("quizId", question.getQuizId());
        item.put("questionText", question.getQuestionText());
        item.put("optionA", question.getOptionA());
        item.put("optionB", question.getOptionB());
        item.put("optionC", question.getOptionC());
        item.put("optionD", question.getOptionD());
        item.put("marks", question.getMarks());
        return item;
    }
}
