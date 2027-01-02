package com.learnova.service;

import com.learnova.config.GeminiApiConfig;
import com.learnova.exception.AcademicAiPolicyException;
import com.learnova.exception.AcademicAiUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.ResourceAccessException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;

import java.util.*;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

@Service
public class GeminiService {
    private static final Logger log = LoggerFactory.getLogger(GeminiService.class);
    private final GeminiApiConfig config;
    private final RestTemplate restTemplate;
    private final AcademicAiPolicy policy;
    // Shared per application instance, protecting the free single-project Helium allowance.
    // The provider remains authoritative across restarts and replicas.
    private final Deque<Instant> recentRequests = new ArrayDeque<>();
    private LocalDate quotaDay;
    private int requestsToday;

    public GeminiService(GeminiApiConfig config, RestTemplate restTemplate, AcademicAiPolicy policy) {
        this.config = config;
        this.restTemplate = restTemplate;
        this.policy = policy;
    }

    public String chat(String prompt) {
        policy.assertAvailableForCurrentStudent();
        AcademicAiPolicy.requireText(prompt, AcademicAiPolicy.MAX_PROMPT_CHARS);
        return callGemini("", List.of(Map.of("role", "user", "parts", List.of(Map.of("text", prompt)))));
    }

    public String chatWithHistory(String systemPrompt, List<Map<String, String>> history) {
        return chatWithHistory(systemPrompt, history, false);
    }

    /** Web search is intentionally disabled; only the study model and sanitized study context are used. */
    public String chatWithHistory(String systemPrompt, List<Map<String, String>> history, boolean useWebSearch) {
        policy.assertAvailableForCurrentStudent();
        if (history == null || history.isEmpty() || history.size() > 12) throw new AcademicAiPolicyException();
        List<Map<String, Object>> contents = new ArrayList<>();
        int total = 0;
        for (Map<String, String> msg : history) {
            if (msg == null) throw new AcademicAiPolicyException();
            String text = msg.get("content");
            AcademicAiPolicy.requireText(text, AcademicAiPolicy.MAX_PROMPT_CHARS);
            total += text.length();
            if (total > AcademicAiPolicy.MAX_PROMPT_CHARS) throw new AcademicAiPolicyException();
            // Client-controlled history cannot supply a privileged system or model role.
            String label = "assistant".equals(msg.get("role")) ? "Earlier assistant excerpt: " : "Learner input: ";
            contents.add(Map.of("role", "user", "parts", List.of(Map.of("text", label + text))));
        }
        return callGemini(systemPrompt, contents);
    }

    @SuppressWarnings("unchecked")
    private String callGemini(String systemInstruction, List<Map<String, Object>> contents) {
        String key = config.getApiKey();
        if (key == null || key.isBlank() || key.equals("your-gemini-api-key")) {
            throw new AcademicAiUnavailableException();
        }
        acquireFreeQuota();
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("x-goog-api-key", key);
        Map<String, Object> body = new HashMap<>();
        body.put("contents", contents);
        body.put("systemInstruction", Map.of("parts", List.of(Map.of("text",
                AcademicAiPolicy.SYSTEM_INSTRUCTION + "\n" + (systemInstruction == null ? "" : systemInstruction)))));
        body.put("safetySettings", List.of(
            Map.of("category", "HARM_CATEGORY_HARASSMENT", "threshold", "BLOCK_MEDIUM_AND_ABOVE"),
            Map.of("category", "HARM_CATEGORY_HATE_SPEECH", "threshold", "BLOCK_MEDIUM_AND_ABOVE"),
            Map.of("category", "HARM_CATEGORY_SEXUALLY_EXPLICIT", "threshold", "BLOCK_MEDIUM_AND_ABOVE"),
            Map.of("category", "HARM_CATEGORY_DANGEROUS_CONTENT", "threshold", "BLOCK_MEDIUM_AND_ABOVE")
        ));
        body.put("generationConfig", Map.of("maxOutputTokens", 4096, "temperature", 0.4));
        try {
            ResponseEntity<Map> response = restTemplate.postForEntity(config.getApiUrl(), new HttpEntity<>(body, headers), Map.class);
            return AcademicAiPolicy.validateReply(extractText(response.getBody()));
        } catch (AcademicAiPolicyException | AcademicAiUnavailableException exception) {
            throw exception;
        } catch (RestClientResponseException exception) {
            // The provider's response body, URI, headers and exception message can contain secrets.
            int status = exception.getStatusCode().value();
            if (status == 429) {
                log.warn("Gemini study request rejected by provider quota/rate limit (HTTP 429)");
            } else {
                log.warn("Gemini study request rejected by provider (HTTP {})", status);
            }
            throw new AcademicAiUnavailableException();
        } catch (ResourceAccessException exception) {
            boolean timeout = false;
            Throwable cause = exception;
            for (int depth = 0; cause != null && depth < 12; depth++, cause = cause.getCause()) {
                if (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException) {
                    timeout = true;
                    break;
                }
            }
            log.warn(timeout ? "Gemini study request timed out" : "Gemini study provider connection failed");
            throw new AcademicAiUnavailableException();
        } catch (Exception exception) {
            // Avoid logging provider messages, generated content or prompts.
            log.warn("Gemini study request failed ({})", exception.getClass().getSimpleName());
            throw new AcademicAiUnavailableException();
        }
    }

    private synchronized void acquireFreeQuota() {
        Instant now = Instant.now();
        LocalDate day = now.atZone(ZoneId.of("America/Los_Angeles")).toLocalDate();
        if (!day.equals(quotaDay)) {
            quotaDay = day;
            requestsToday = 0;
        }
        Instant minuteAgo = now.minusSeconds(60);
        while (!recentRequests.isEmpty() && !recentRequests.peekFirst().isAfter(minuteAgo)) {
            recentRequests.removeFirst();
        }
        if (recentRequests.size() >= 5 || requestsToday >= 20) {
            log.warn("Gemini study request skipped by local free quota guard ({})",
                    requestsToday >= 20 ? "daily limit" : "rolling minute limit");
            throw new AcademicAiUnavailableException();
        }
        recentRequests.addLast(now);
        requestsToday++;
    }

    private String extractText(Map<?, ?> body) {
        if (body == null) throw new AcademicAiUnavailableException();
        if (body.get("promptFeedback") instanceof Map<?, ?> feedback && feedback.containsKey("blockReason")) {
            throw new AcademicAiPolicyException();
        }
        if (!(body.get("candidates") instanceof List<?> candidates) || candidates.isEmpty()
                || !(candidates.get(0) instanceof Map<?, ?> candidate)) {
            throw new AcademicAiUnavailableException();
        }
        String finish = Objects.toString(candidate.get("finishReason"), "STOP");
        if (!"STOP".equals(finish)) {
            if ("MAX_TOKENS".equals(finish)) throw new AcademicAiUnavailableException();
            throw new AcademicAiPolicyException();
        }
        if (!(candidate.get("content") instanceof Map<?, ?> content)
                || !(content.get("parts") instanceof List<?> parts)) throw new AcademicAiUnavailableException();
        StringBuilder text = new StringBuilder();
        for (Object item : parts) {
            if (item instanceof Map<?, ?> part && !Boolean.TRUE.equals(part.get("thought"))
                    && part.get("text") instanceof String value) text.append(value);
        }
        return text.toString();
    }
}
