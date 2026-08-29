package com.learnova.controller;

import com.learnova.model.ProgressTracking;
import com.learnova.service.ProgressService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/progress")
public class ProgressController {

    private final ProgressService progressService;

    public ProgressController(ProgressService progressService) {
        this.progressService = progressService;
    }

    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<ProgressTracking>> getProgress(@PathVariable Long studentId) {
        return ResponseEntity.ok(progressService.getStudentProgress(studentId));
    }

    @GetMapping("/student/{studentId}/overview")
    public ResponseEntity<Map<String, Object>> getOverview(@PathVariable Long studentId) {
        return ResponseEntity.ok(progressService.getStudentOverview(studentId));
    }

    @PostMapping("/student/{studentId}/complete-topic")
    public ResponseEntity<ProgressTracking> markTopicComplete(@PathVariable Long studentId, @RequestBody Map<String, Object> body) {
        Long subjectId = Long.valueOf(body.get("subjectId").toString());
        return ResponseEntity.ok(progressService.markTopicComplete(studentId, subjectId));
    }

    @PostMapping("/update")
    public ResponseEntity<ProgressTracking> updateProgress(@RequestBody Map<String, Object> body) {
        Long studentId = Long.valueOf(body.get("studentId").toString());
        Long subjectId = Long.valueOf(body.get("subjectId").toString());
        int completed = Integer.parseInt(body.get("topicsCompleted").toString());
        return ResponseEntity.ok(progressService.updateProgress(studentId, subjectId, completed));
    }
}
