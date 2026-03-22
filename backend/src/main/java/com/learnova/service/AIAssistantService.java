package com.learnova.service;

import com.learnova.dto.ChatRequest;
import com.learnova.dto.ChatResponse;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class AIAssistantService {

    private static final String SYSTEM_PROMPT =
        "You are Skillnex AI, a helpful and friendly study assistant for students. " +
        "Your role is to help students understand concepts clearly, solve problems step by step, " +
        "encourage curiosity, and make learning enjoyable. Always use simple, student-friendly language. " +
        "Keep answers concise yet complete. Use bullet points, numbered steps, or examples when helpful. " +
        "If a student seems frustrated, be encouraging and supportive.";

    private final GeminiService geminiService;

    public AIAssistantService(GeminiService geminiService) {
        this.geminiService = geminiService;
    }

    public ChatResponse chat(ChatRequest request) {
        try {
            List<Map<String, String>> messages = new ArrayList<>();

            // Add history
            if (request.getHistory() != null) {
                messages.addAll(request.getHistory());
            }

            // Add current message with optional subject context
            String userMessage = request.getMessage();
            if (request.getSubjectContext() != null && !request.getSubjectContext().isEmpty()) {
                userMessage = "[Context: Student is studying " + request.getSubjectContext() + "] " + userMessage;
            }
            messages.add(Map.of("role", "user", "content", userMessage));

            String reply = geminiService.chatWithHistory(SYSTEM_PROMPT, messages);
            return new ChatResponse(reply, true, null);
        } catch (Exception e) {
            return new ChatResponse(null, false, "Failed to get AI response: " + e.getMessage());
        }
    }
}
