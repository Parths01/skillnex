package com.learnova.service;

import com.learnova.config.GeminiApiConfig;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class GeminiService {

    private final GeminiApiConfig config;
    private final RestTemplate restTemplate;

    public GeminiService(GeminiApiConfig config, RestTemplate restTemplate) {
        this.config = config;
        this.restTemplate = restTemplate;
    }

    /**
     * Simple single-turn prompt → response.
     */
    public String chat(String prompt) {
        Map<String, Object> part = Map.of("text", prompt);
        Map<String, Object> content = Map.of("parts", List.of(part));
        return callGemini(null, List.of(content));
    }

    /**
     * Multi-turn conversation with system instruction.
     * history: List of {role: "user"/"assistant", content: "..."}
     */
    public String chatWithHistory(String systemPrompt, List<Map<String, String>> history) {
        List<Map<String, Object>> contents = new ArrayList<>();
        for (Map<String, String> msg : history) {
            String role = "assistant".equals(msg.get("role")) ? "model" : "user";
            contents.add(Map.of(
                "role", role,
                "parts", List.of(Map.of("text", msg.get("content")))
            ));
        }
        return callGemini(systemPrompt, contents);
    }

    @SuppressWarnings("unchecked")
    private String callGemini(String systemInstruction, List<Map<String, Object>> contents) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        Map<String, Object> body = new HashMap<>();
        body.put("contents", contents);

        if (systemInstruction != null && !systemInstruction.isEmpty()) {
            body.put("systemInstruction", Map.of(
                "parts", List.of(Map.of("text", systemInstruction))
            ));
        }

        // Safety settings — turn off blocking so study content isn't filtered
        body.put("safetySettings", List.of(
            Map.of("category", "HARM_CATEGORY_HARASSMENT",        "threshold", "BLOCK_NONE"),
            Map.of("category", "HARM_CATEGORY_HATE_SPEECH",       "threshold", "BLOCK_NONE"),
            Map.of("category", "HARM_CATEGORY_SEXUALLY_EXPLICIT", "threshold", "BLOCK_NONE"),
            Map.of("category", "HARM_CATEGORY_DANGEROUS_CONTENT", "threshold", "BLOCK_NONE")
        ));

        body.put("generationConfig", Map.of(
            "maxOutputTokens", 2048,
            "temperature", 0.7
        ));

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(
                config.getApiUrl(), request, Map.class
            );
            return extractText(response.getBody());
        } catch (Exception e) {
            return "AI service unavailable: " + e.getMessage();
        }
    }

    @SuppressWarnings("unchecked")
    private String extractText(Map<?, ?> body) {
        if (body == null) return "No response from AI";
        List<Map<String, Object>> candidates = (List<Map<String, Object>>) body.get("candidates");
        if (candidates == null || candidates.isEmpty()) return "Empty response from AI";
        Map<String, Object> content = (Map<String, Object>) candidates.get(0).get("content");
        if (content == null) return "No content in response";
        List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
        if (parts == null || parts.isEmpty()) return "No parts in response";
        return (String) parts.get(0).get("text");
    }
}
