package com.learnova.controller;

import com.learnova.model.Quiz;
import com.learnova.service.QuizService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/quizzes")
public class QuizController {
    private final QuizService quizService;
    public QuizController(QuizService quizService) { this.quizService = quizService; }

    @PostMapping
    public ResponseEntity<Quiz> create(@RequestBody Quiz quiz) { return ResponseEntity.ok(quizService.create(quiz)); }

    @GetMapping("/{id}")
    public ResponseEntity<Quiz> get(@PathVariable Long id) {
        return quizService.getById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/topic/{topicId}")
    public ResponseEntity<List<Quiz>> getByTopic(@PathVariable Long topicId) {
        return ResponseEntity.ok(quizService.getByTopicId(topicId));
    }
}
