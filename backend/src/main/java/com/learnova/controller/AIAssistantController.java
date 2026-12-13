package com.learnova.controller;

import com.learnova.dto.ChatRequest;
import com.learnova.dto.ChatResponse;
import com.learnova.service.AIAssistantService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai/assistant")
@SecurityRequirement(name = "bearerAuth")
public class AIAssistantController {

    private final AIAssistantService aiAssistantService;

    public AIAssistantController(AIAssistantService aiAssistantService) {
        this.aiAssistantService = aiAssistantService;
    }

    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@RequestBody ChatRequest request, Authentication authentication) {
        String role = authentication.getAuthorities().stream()
            .map(authority -> authority.getAuthority().replace("ROLE_", "").toLowerCase())
            .findFirst()
            .orElse("user");
        return ResponseEntity.ok(aiAssistantService.chat(request, role));
    }
}
