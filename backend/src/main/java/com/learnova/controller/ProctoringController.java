package com.learnova.controller;

import com.learnova.dto.ProctoringLogRequest;
import com.learnova.model.ProctoringLog;
import com.learnova.service.ProctoringService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/proctor")
public class ProctoringController {
    private final ProctoringService proctoringService;
    public ProctoringController(ProctoringService proctoringService) { this.proctoringService = proctoringService; }

    @PostMapping("/log")
    public ResponseEntity<ProctoringLog> log(@RequestBody ProctoringLogRequest request) {
        return ResponseEntity.ok(proctoringService.logViolation(request));
    }

    @PostMapping("/terminate")
    public ResponseEntity<Void> terminate(@RequestBody Map<String, Object> body) {
        Long attemptId = Long.valueOf(body.get("attemptId").toString());
        String reason = (String) body.get("reason");
        proctoringService.terminateExam(attemptId, reason);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/logs/{attemptId}")
    public ResponseEntity<List<ProctoringLog>> getLogs(@PathVariable Long attemptId) {
        return ResponseEntity.ok(proctoringService.getLogsForAttempt(attemptId));
    }
}
