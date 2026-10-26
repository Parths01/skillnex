package com.learnova.controller;

import com.learnova.model.Question;
import com.learnova.repository.QuestionRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/questions")
public class QuestionController {

    private final QuestionRepository questionRepository;

    public QuestionController(QuestionRepository questionRepository) {
        this.questionRepository = questionRepository;
    }

    @GetMapping
    public ResponseEntity<List<Question>> getAll() {
        return ResponseEntity.ok(questionRepository.findAll());
    }

    @GetMapping("/subject/{subjectId}/practice")
    public ResponseEntity<List<Question>> getPractice(@PathVariable Long subjectId) {
        return ResponseEntity.ok(questionRepository.findBySubjectIdAndExamIdIsNull(subjectId));
    }

    @PostMapping
    public ResponseEntity<Question> create(@RequestBody Question question) {
        if (question.getMarks() == null) {
            question.setMarks(1);
        }
        return ResponseEntity.ok(questionRepository.save(question));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Question> getById(@PathVariable Long id) {
        return questionRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        if (questionRepository.existsById(id)) {
            questionRepository.deleteById(id);
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.notFound().build();
    }
}
