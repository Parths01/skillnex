package com.learnova.controller;

import com.learnova.service.ProgressService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/progress")
public class ProgressController {
    private final ProgressService progressService;
    public ProgressController(ProgressService progressService) { this.progressService = progressService; }

    @GetMapping("/{studentId}")
    public ResponseEntity<List<Map<String, Object>>> get(@PathVariable Long studentId) {
        return ResponseEntity.ok(progressService.getStudentProgress(studentId));
    }

    @PutMapping("/update")
    public ResponseEntity<Void> update(@RequestBody Map<String, Object> body) {
        Long studentId = Long.valueOf(body.get("studentId").toString());
        Long subjectId = Long.valueOf(body.get("subjectId").toString());
        int topicsCompleted = Integer.parseInt(body.get("topicsCompleted").toString());
        int totalTopics = Integer.parseInt(body.get("totalTopics").toString());
        progressService.updateProgress(studentId, subjectId, topicsCompleted, totalTopics);
        return ResponseEntity.ok().build();
    }
}
