package com.learnova.controller;

import com.learnova.model.Exam;
import com.learnova.model.ExamAttempt;
import com.learnova.model.Question;
import com.learnova.service.ExamService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/exams")
public class ExamController {

    private final ExamService examService;

    public ExamController(ExamService examService) {
        this.examService = examService;
    }

    @GetMapping
    public ResponseEntity<List<Exam>> getAll() {
        return ResponseEntity.ok(examService.getAll());
    }

    @PostMapping
    public ResponseEntity<Exam> create(@RequestBody Exam exam) {
        return ResponseEntity.ok(examService.create(exam));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Exam> get(@PathVariable Long id) {
        return examService.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/questions")
    public ResponseEntity<List<Map<String, Object>>> getQuestions(@PathVariable Long id) {
        return ResponseEntity.ok(examService.getQuestionsForExam(id));
    }

    @GetMapping("/subject/{subjectId}")
    public ResponseEntity<List<Exam>> getBySubject(@PathVariable Long subjectId) {
        return ResponseEntity.ok(examService.getBySubjectId(subjectId));
    }

    @GetMapping("/teacher/{teacherId}/results")
    public ResponseEntity<List<Map<String, Object>>> getTeacherResults(@PathVariable Long teacherId) {
        return ResponseEntity.ok(examService.getTeacherResults(teacherId));
    }

    @PostMapping("/{id}/start")
    public ResponseEntity<ExamAttempt> start(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Long studentId = body.containsKey("studentId") && body.get("studentId") != null
                ? Long.valueOf(body.get("studentId").toString())
                : 1001L;
        return ResponseEntity.ok(examService.startAttempt(id, studentId));
    }

    @PostMapping("/attempts/{attemptId}/submit")
    public ResponseEntity<?> submit(@PathVariable Long attemptId, @RequestBody Map<String, Object> body) {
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
        return examService.submitAttempt(attemptId, answers)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/attempts/{attemptId}/result")
    public ResponseEntity<?> getResult(@PathVariable Long attemptId) {
        return examService.getAttemptResult(attemptId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping({"/attempts/student/{studentId}", "/student/{studentId}/attempts"})
    public ResponseEntity<List<ExamAttempt>> getStudentAttempts(@PathVariable Long studentId) {
        return ResponseEntity.ok(examService.getStudentAttempts(studentId));
    }
}
