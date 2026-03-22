package com.learnova.controller;

import com.learnova.model.Exam;
import com.learnova.service.ExamService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/exams")
public class ExamController {
    private final ExamService examService;
    public ExamController(ExamService examService) { this.examService = examService; }

    @PostMapping
    public ResponseEntity<Exam> create(@RequestBody Exam exam) { return ResponseEntity.ok(examService.create(exam)); }

    @GetMapping("/{id}")
    public ResponseEntity<Exam> get(@PathVariable Long id) {
        return examService.getById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/subject/{subjectId}")
    public ResponseEntity<List<Exam>> getBySubject(@PathVariable Long subjectId) {
        return ResponseEntity.ok(examService.getBySubjectId(subjectId));
    }

    @PutMapping("/{id}/schedule")
    public ResponseEntity<Exam> schedule(@PathVariable Long id) {
        return examService.schedule(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }
}
