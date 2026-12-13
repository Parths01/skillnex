package com.learnova.controller;

import com.learnova.dto.DoubtRequest;
import com.learnova.dto.AnswerDoubtRequest;
import com.learnova.model.Doubt;
import com.learnova.service.DoubtService;
import com.learnova.service.ResourceAuthorizationService;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/doubts")
@SecurityRequirement(name = "bearerAuth")
public class DoubtController {
    private final DoubtService doubtService;
    private final ResourceAuthorizationService authorizationService;
    public DoubtController(DoubtService doubtService, ResourceAuthorizationService authorizationService) {
        this.doubtService = doubtService;
        this.authorizationService = authorizationService;
    }

    @GetMapping
    public ResponseEntity<List<Doubt>> getAll() {
        return ResponseEntity.ok(doubtService.getAllDoubts());
    }

    @PostMapping
    public ResponseEntity<Doubt> submit(@Valid @RequestBody DoubtRequest request, Authentication authentication) {
        request.setStudentId(authorizationService.currentUser(authentication).getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(doubtService.submitDoubt(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Doubt> get(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(authorizationService.requireDoubtOwnerOrStaff(authentication, id));
    }

    @GetMapping("/student/{studentId}")
    public ResponseEntity<List<Doubt>> getByStudent(@PathVariable Long studentId, Authentication authentication) {
        authorizationService.requireSelfOrAdmin(authentication, studentId);
        return ResponseEntity.ok(doubtService.getStudentDoubts(studentId));
    }

    @PutMapping("/{id}/answer")
    public ResponseEntity<Doubt> answer(
            @PathVariable Long id, @Valid @RequestBody AnswerDoubtRequest request, Authentication authentication) {
        authorizationService.requireDoubtStaff(authentication, id);
        return doubtService.answerDoubt(id, request.teacherAnswer())
                .map(ResponseEntity::ok)
                .orElseThrow(com.learnova.exception.ResourceNotFoundException::new);
    }

    @PutMapping("/{id}/ai-solve")
    public ResponseEntity<Doubt> solveWithAI(@PathVariable Long id, Authentication authentication) {
        authorizationService.requireDoubtStaff(authentication, id);
        return doubtService.solveWithAI(id)
                .map(ResponseEntity::ok)
                .orElseThrow(com.learnova.exception.ResourceNotFoundException::new);
    }
}
