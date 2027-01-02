package com.learnova.service;

import com.learnova.config.GeminiApiConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class GeminiService {

    private static final Logger log = LoggerFactory.getLogger(GeminiService.class);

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
        if (!hasValidApiKey()) {
            return generateOfflineFallback(prompt);
        }
        Map<String, Object> part = Map.of("text", prompt);
        Map<String, Object> content = Map.of("parts", List.of(part));
        return callGemini(null, List.of(content), prompt);
    }

    /**
     * Multi-turn conversation with system instruction.
     */
    public String chatWithHistory(String systemPrompt, List<Map<String, String>> history) {
        return chatWithHistory(systemPrompt, history, false);
    }

    /**
     * Multi-turn conversation with optional Google Search grounding.
     */
    public String chatWithHistory(String systemPrompt, List<Map<String, String>> history, boolean useWebSearch) {
        if (!hasValidApiKey()) {
            String lastMessage = history.isEmpty() ? "Hello" : history.get(history.size() - 1).getOrDefault("content", "Hello");
            return generateOfflineFallback(lastMessage);
        }
        List<Map<String, Object>> contents = new ArrayList<>();
        for (Map<String, String> msg : history) {
            String role = "assistant".equals(msg.get("role")) ? "model" : "user";
            contents.add(Map.of(
                "role", role,
                "parts", List.of(Map.of("text", msg.get("content")))
            ));
        }
        String lastMsg = history.isEmpty() ? "" : history.get(history.size() - 1).getOrDefault("content", "");
        return callGemini(systemPrompt, contents, lastMsg, useWebSearch);
    }

    private boolean hasValidApiKey() {
        String key = config.getApiKey();
        return key != null && !key.trim().isEmpty() && !key.equals("your-gemini-api-key");
    }

    @SuppressWarnings("unchecked")
    private String callGemini(String systemInstruction, List<Map<String, Object>> contents, String fallbackPrompt) {
        return callGemini(systemInstruction, contents, fallbackPrompt, false);
    }

    @SuppressWarnings("unchecked")
    private String callGemini(String systemInstruction, List<Map<String, Object>> contents, String fallbackPrompt, boolean useWebSearch) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-goog-api-key", config.getApiKey());

        Map<String, Object> body = new HashMap<>();
        body.put("contents", contents);

        if (systemInstruction != null && !systemInstruction.isEmpty()) {
            body.put("systemInstruction", Map.of(
                "parts", List.of(Map.of("text", systemInstruction))
            ));
        }

        if (useWebSearch) {
            body.put("tools", List.of(Map.of("google_search", Map.of())));
        }

        body.put("safetySettings", List.of(
            Map.of("category", "HARM_CATEGORY_HARASSMENT",        "threshold", "BLOCK_MEDIUM_AND_ABOVE"),
            Map.of("category", "HARM_CATEGORY_HATE_SPEECH",       "threshold", "BLOCK_MEDIUM_AND_ABOVE"),
            Map.of("category", "HARM_CATEGORY_SEXUALLY_EXPLICIT", "threshold", "BLOCK_MEDIUM_AND_ABOVE"),
            Map.of("category", "HARM_CATEGORY_DANGEROUS_CONTENT", "threshold", "BLOCK_MEDIUM_AND_ABOVE")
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
            String text = extractText(response.getBody());
            if (text != null && !text.isEmpty()) {
                return text;
            }
        } catch (Exception e) {
            log.warn("Gemini API call failed ({}). Using offline study fallback.", e.getClass().getSimpleName());
        }
        return generateOfflineFallback(fallbackPrompt);
    }

    @SuppressWarnings("unchecked")
    private String extractText(Map<?, ?> body) {
        if (body == null) return null;
        List<Map<String, Object>> candidates = (List<Map<String, Object>>) body.get("candidates");
        if (candidates == null || candidates.isEmpty()) return null;
        Map<String, Object> content = (Map<String, Object>) candidates.get(0).get("content");
        if (content == null) return null;
        List<Map<String, Object>> parts = (List<Map<String, Object>>) content.get("parts");
        if (parts == null || parts.isEmpty()) return null;
        return (String) parts.get(0).get("text");
    }

    private String generateOfflineFallback(String prompt) {
        String lower = prompt != null ? prompt.toLowerCase() : "";
        if (lower.contains("quadratic") || lower.contains("equation")) {
            return "### 📚 Quadratic Equations Overview\n\n" +
                   "A quadratic equation is a second-order polynomial equation in a single variable $x$:\n\n" +
                   "$$ax^2 + bx + c = 0$$\n\n" +
                   "**Key Concepts:**\n" +
                   "- **Discriminant (D):** $D = b^2 - 4ac$\n" +
                   "  - If $D > 0$: Two distinct real roots\n" +
                   "  - If $D = 0$: Two equal real roots\n" +
                   "  - If $D < 0$: Complex conjugate roots\n" +
                   "- **Quadratic Formula:** $x = \\frac{-b \\pm \\sqrt{b^2 - 4ac}}{2a}$\n\n" +
                   "*(💡 Set your GEMINI_API_KEY in environment variables for dynamic real-time AI generation.)*";
        } else if (lower.contains("newton") || lower.contains("motion") || lower.contains("force")) {
            return "### ⚡ Newton's Laws of Motion\n\n" +
                   "1. **First Law (Inertia):** An object remains at rest or in uniform motion unless acted upon by a net external force.\n" +
                   "2. **Second Law ($F = ma$):** Force equals mass multiplied by acceleration.\n" +
                   "3. **Third Law:** For every action, there is an equal and opposite reaction.\n\n" +
                   "*(💡 Set your GEMINI_API_KEY in environment variables for dynamic real-time AI generation.)*";
        } else if (lower.contains("doubt") || lower.contains("solve") || lower.contains("help")) {
            return "### 💡 Step-by-Step Solution\n\n" +
                   "1. **Understand the Problem:** Identify the known variables and what you need to find.\n" +
                   "2. **Apply the Core Formula/Rule:** Write down the relevant theorem or formula.\n" +
                   "3. **Compute Step-by-Step:** Substitute values and simplify systematically.\n" +
                   "4. **Verify:** Check units and consistency of the final answer.\n\n" +
                   "*(💡 Set your GEMINI_API_KEY in environment variables for dynamic real-time AI generation.)*";
        }
        return "### 🎓 Skillnex AI Tutor\n\n" +
               "Here is a structured explanation of the topic:\n\n" +
               "- **Core Concept:** Breakdown of foundational definitions and key principles.\n" +
               "- **Practical Application:** Real-world examples and step-by-step problem-solving.\n" +
               "- **Key Takeaway:** Memorization tips and active recall points.\n\n" +
               "*(💡 Live AI is ready! Set `GEMINI_API_KEY` in environment variables or `.env` to enable full Google Gemini 2.5 Flash generation.)*";
    }
}
