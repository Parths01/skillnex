package com.learnova.controller;

import com.learnova.model.Question;
import com.learnova.model.Quiz;
import com.learnova.service.QuizService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/quizzes")
public class QuizController {

    private final QuizService quizService;

    public QuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    @PostMapping
    public ResponseEntity<Quiz> create(@RequestBody Quiz quiz) {
        return ResponseEntity.ok(quizService.create(quiz));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Quiz> get(@PathVariable Long id) {
        return quizService.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/questions")
    public ResponseEntity<List<Question>> getQuestions(@PathVariable Long id) {
        return ResponseEntity.ok(quizService.getQuestionsForQuiz(id));
    }

    @GetMapping("/topic/{topicId}")
    public ResponseEntity<List<Quiz>> getByTopic(@PathVariable Long topicId) {
        return ResponseEntity.ok(quizService.getByTopicId(topicId));
    }

    @PostMapping("/{id}/submit")
    public ResponseEntity<Map<String, Object>> submit(@PathVariable Long id, @RequestBody Map<String, Object> body) {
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
}
