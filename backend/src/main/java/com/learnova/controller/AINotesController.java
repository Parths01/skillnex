package com.learnova.controller;

import com.learnova.dto.AINotesRequest;
import com.learnova.dto.AINotesResponse;
import com.learnova.service.AINotesService;
import com.learnova.service.ResourceAuthorizationService;
import org.springframework.security.core.Authentication;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ai/notes")
@SecurityRequirement(name = "bearerAuth")
public class AINotesController {

    private final AINotesService aiNotesService;

    private final ResourceAuthorizationService authorization;

    public AINotesController(AINotesService aiNotesService, ResourceAuthorizationService authorization) {
        this.aiNotesService = aiNotesService;
        this.authorization = authorization;
    }

    @PostMapping("/generate")
    public ResponseEntity<AINotesResponse> generate(@RequestBody AINotesRequest request, Authentication authentication) {
        if (request.getTopicId() != null) {
            Long topicId;
            try {
                topicId = Long.valueOf(request.getTopicId());
                if (topicId <= 0) throw new NumberFormatException();
            } catch (NumberFormatException invalid) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid topic ID");
            }
            authorization.requireTopicReader(authentication, topicId);
        }
        // Generation is an unsaved draft, for both learner and teacher. Teachers
        // explicitly review and save local material using the staff-only notes endpoint.
        return ResponseEntity.ok(aiNotesService.generateNotes(request));
    }

    @PostMapping("/simplify")
    public ResponseEntity<AINotesResponse> simplify(@RequestBody Map<String, String> body) {
        String content = body.get("content");
        String gradeLevel = body.getOrDefault("gradeLevel", "general");
        return ResponseEntity.ok(aiNotesService.simplify(content, gradeLevel));
    }

    @PostMapping("/expand")
    public ResponseEntity<AINotesResponse> expand(@RequestBody Map<String, String> body) {
        String content = body.get("content");
        String gradeLevel = body.getOrDefault("gradeLevel", "general");
        return ResponseEntity.ok(aiNotesService.expand(content, gradeLevel));
    }

    @PostMapping("/summarize")
    public ResponseEntity<AINotesResponse> summarize(@RequestBody Map<String, String> body) {
        String content = body.get("content");
        return ResponseEntity.ok(aiNotesService.summarize(content));
    }

    @PostMapping("/questions")
    public ResponseEntity<AINotesResponse> practiceQuestions(@RequestBody Map<String, Object> body) {
        String topicName = (String) body.get("topicName");
        String gradeLevel = (String) body.getOrDefault("gradeLevel", "general");
        String difficulty = (String) body.getOrDefault("difficulty", "mixed");
        String instructions = (String) body.getOrDefault("instructions", "");
        int count = body.containsKey("count") ? Integer.parseInt(body.get("count").toString()) : 5;
        return ResponseEntity.ok(aiNotesService.generatePracticeQuestions(topicName, gradeLevel, count, difficulty, instructions));
    }
}
