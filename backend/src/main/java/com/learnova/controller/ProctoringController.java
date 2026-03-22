package com.learnova.controller;

import com.learnova.dto.ProctoringLogRequest;
import com.learnova.model.ProctoringLog;
import com.learnova.service.ProctoringService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/proctor")
public class ProctoringController {

    private final ProctoringService proctoringService;

    public ProctoringController(ProctoringService proctoringService) {
        this.proctoringService = proctoringService;
    }

    @PostMapping("/log")
    public ResponseEntity<ProctoringLog> logViolation(@RequestBody ProctoringLogRequest request) {
        return ResponseEntity.ok(proctoringService.logViolation(request));
    }

    @PostMapping("/terminate")
    public ResponseEntity<Map<String, String>> terminateExam(@RequestBody Map<String, Object> body) {
        UUID attemptId = UUID.fromString(body.get("attemptId").toString());
        String reason = (String) body.get("reason");
        proctoringService.terminateExam(attemptId, reason);
        return ResponseEntity.ok(Map.of("status", "terminated", "reason", reason));
    }

    @GetMapping("/logs/{attemptId}")
    public ResponseEntity<List<ProctoringLog>> getLogs(@PathVariable UUID attemptId) {
        return ResponseEntity.ok(proctoringService.getLogsForAttempt(attemptId));
    }
}
