package com.learnova.controller;

import com.learnova.dto.DoubtRequest;
import com.learnova.model.Doubt;
import com.learnova.service.DoubtService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/doubts")
public class DoubtController {
    private final DoubtService doubtService;
    public DoubtController(DoubtService doubtService) { this.doubtService = doubtService; }

    @GetMapping
    public ResponseEntity<List<Doubt>> getAll() {
        return ResponseEntity.ok(doubtService.getAllDoubts());
    }

    @PostMapping
    public ResponseEntity<Doubt> submit(@RequestBody DoubtRequest request) {
        return ResponseEntity.ok(doubtService.submitDoubt(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Doubt> get(@PathVariable Long id) {
        return doubtService.getDoubt(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<Doubt>> getByStudent(@PathVariable Long studentId) {
        return ResponseEntity.ok(doubtService.getStudentDoubts(studentId));
    }

    @PutMapping("/{id}/answer")
    public ResponseEntity<Doubt> answer(@PathVariable Long id, @RequestBody java.util.Map<String, String> body) {
        String teacherAnswer = body.get("teacherAnswer");
        return doubtService.answerDoubt(id, teacherAnswer)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/ai-solve")
    public ResponseEntity<Doubt> solveWithAI(@PathVariable Long id) {
        return doubtService.solveWithAI(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
