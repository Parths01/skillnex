package com.learnova.controller;

import com.learnova.model.Exam;
import com.learnova.service.ExamService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/exams")
public class ExamController {

    private final ExamService examService;

    public ExamController(ExamService examService) {
        this.examService = examService;
    }

    @PostMapping
    public ResponseEntity<Exam> createExam(@RequestBody Exam exam) {
        return ResponseEntity.ok(examService.createExam(exam));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Exam> getExam(@PathVariable UUID id) {
        return examService.getExam(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/subject/{subjectId}")
    public ResponseEntity<List<Exam>> getExamsBySubject(@PathVariable UUID subjectId) {
        return ResponseEntity.ok(examService.getExamsBySubject(subjectId));
    }

    @PutMapping("/{id}/schedule")
    public ResponseEntity<Exam> scheduleExam(@PathVariable UUID id) {
        return ResponseEntity.ok(examService.scheduleExam(id));
    }
}
