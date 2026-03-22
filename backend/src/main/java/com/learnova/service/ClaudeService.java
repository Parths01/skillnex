package com.learnova.service;

import com.learnova.config.ClaudeApiConfig;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class ClaudeService {

    private final ClaudeApiConfig config;
    private final RestTemplate restTemplate;

    public ClaudeService(ClaudeApiConfig config, RestTemplate restTemplate) {
        this.config = config;
        this.restTemplate = restTemplate;
    }

    public String chat(String prompt) {
        return callClaude(List.of(Map.of("role", "user", "content", prompt)));
    }

    public String chatWithHistory(String systemPrompt, List<Map<String, String>> messages) {
        HttpHeaders headers = buildHeaders();
        Map<String, Object> body = new HashMap<>();
        body.put("model", config.getModel());
        body.put("max_tokens", 2048);
        body.put("system", systemPrompt);
        body.put("messages", messages);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(config.getApiUrl(), request, Map.class);
            return extractText(response.getBody());
        } catch (Exception e) {
            return "AI service unavailable: " + e.getMessage();
        }
    }

    private String callClaude(List<Map<String, String>> messages) {
        HttpHeaders headers = buildHeaders();
        Map<String, Object> body = new HashMap<>();
        body.put("model", config.getModel());
        body.put("max_tokens", 2048);
        body.put("messages", messages);

        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);
        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(config.getApiUrl(), request, Map.class);
            return extractText(response.getBody());
        } catch (Exception e) {
            return "AI service unavailable: " + e.getMessage();
        }
    }

    private HttpHeaders buildHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.set("x-api-key", config.getApiKey());
        headers.set("anthropic-version", "2023-06-01");
        headers.setContentType(MediaType.APPLICATION_JSON);
        return headers;
    }

    @SuppressWarnings("unchecked")
    private String extractText(Map responseBody) {
        if (responseBody == null) return "No response from AI";
        List<Map<String, Object>> content = (List<Map<String, Object>>) responseBody.get("content");
        if (content == null || content.isEmpty()) return "Empty response from AI";
        return (String) content.get(0).get("text");
    }
}
