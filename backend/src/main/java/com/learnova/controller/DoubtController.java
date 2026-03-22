package com.learnova.controller;

import com.learnova.dto.DoubtRequest;
import com.learnova.model.Doubt;
import com.learnova.service.DoubtService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/doubts")
public class DoubtController {

    private final DoubtService doubtService;

    public DoubtController(DoubtService doubtService) {
        this.doubtService = doubtService;
    }

    @PostMapping
    public ResponseEntity<Doubt> submitDoubt(@RequestBody DoubtRequest request) {
        return ResponseEntity.ok(doubtService.submitDoubt(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Doubt> getDoubt(@PathVariable UUID id) {
        return ResponseEntity.ok(doubtService.getDoubt(id));
    }

    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<Doubt>> getDoubtsByStudent(@PathVariable UUID studentId) {
        return ResponseEntity.ok(doubtService.getStudentDoubts(studentId));
    }
}
