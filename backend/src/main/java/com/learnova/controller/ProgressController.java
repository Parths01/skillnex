package com.learnova.controller;

import com.learnova.service.ProgressService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/progress")
public class ProgressController {

    private final ProgressService progressService;

    public ProgressController(ProgressService progressService) {
        this.progressService = progressService;
    }

    @GetMapping("/{studentId}")
    public ResponseEntity<List<Map<String, Object>>> getStudentProgress(@PathVariable UUID studentId) {
        return ResponseEntity.ok(progressService.getStudentProgress(studentId));
    }

    @PutMapping("/update")
    public ResponseEntity<Map<String, String>> updateProgress(@RequestBody Map<String, Object> body) {
        UUID studentId = UUID.fromString(body.get("studentId").toString());
        UUID subjectId = UUID.fromString(body.get("subjectId").toString());
        int topicsCompleted = (Integer) body.get("topicsCompleted");
        int totalTopics = (Integer) body.get("totalTopics");
        progressService.updateProgress(studentId, subjectId, topicsCompleted, totalTopics);
        return ResponseEntity.ok(Map.of("status", "updated"));
    }
}
