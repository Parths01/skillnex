package com.learnova.service;

import com.learnova.config.GeminiApiConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpEntity;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestTemplate;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GeminiServiceTest {

    @Mock
    private GeminiApiConfig config;
    @Mock
    private RestTemplate restTemplate;

    @Test
    void providesOfflineFallbacksForKnownStudyTopicsWithoutCallingApi() {
        when(config.getApiKey()).thenReturn("your-gemini-api-key");
        GeminiService service = new GeminiService(config, restTemplate);

        assertTrue(service.chat("Explain a quadratic equation").contains("Quadratic Equations"));
        assertTrue(service.chat("Explain Newton's laws of motion").contains("Newton's Laws"));
        assertTrue(service.chat("Help me solve a doubt").contains("Step-by-Step Solution"));
        assertTrue(service.chat("Explain a new topic").contains("Skillnex AI Tutor"));
        verify(restTemplate, never()).postForEntity(any(String.class), any(HttpEntity.class), eq(Map.class));
    }

    @Test
    void extractsSuccessfulApiResponseText() {
        useValidApiKey();
        doReturn(ResponseEntity.ok(response("Generated answer"))).when(restTemplate)
                .postForEntity(eq("gemini-endpoint"), any(HttpEntity.class), eq(Map.class));
        GeminiService service = new GeminiService(config, restTemplate);

        assertEquals("Generated answer", service.chat("Explain gravity"));
    }

    @Test
    void usesOfflineFallbackWhenApiFailsOrReturnsNoCandidates() {
        useValidApiKey();
        GeminiService service = new GeminiService(config, restTemplate);
        doThrow(new IllegalStateException("unavailable")).when(restTemplate)
                .postForEntity(eq("gemini-endpoint"), any(HttpEntity.class), eq(Map.class));

        assertTrue(service.chat("Explain an equation").contains("Quadratic Equations"));
        doReturn(ResponseEntity.ok(Map.of("candidates", List.of()))).when(restTemplate)
                .postForEntity(eq("gemini-endpoint"), any(HttpEntity.class), eq(Map.class));
        assertTrue(service.chat("Explain force").contains("Newton's Laws"));
    }

    @Test
    void mapsChatHistoryAndOptionalSearchToolIntoTheApiRequest() {
        useValidApiKey();
        doReturn(ResponseEntity.ok(response("Grounded answer"))).when(restTemplate)
                .postForEntity(eq("gemini-endpoint"), any(HttpEntity.class), eq(Map.class));
        GeminiService service = new GeminiService(config, restTemplate);
        List<Map<String, String>> history = List.of(
                Map.of("role", "assistant", "content", "Earlier response"),
                Map.of("role", "user", "content", "Current question"));

        assertEquals("Grounded answer", service.chatWithHistory("System guidance", history, true));

        ArgumentCaptor<HttpEntity> request = ArgumentCaptor.forClass(HttpEntity.class);
        verify(restTemplate).postForEntity(eq("gemini-endpoint"), request.capture(), eq(Map.class));
        Map<?, ?> body = (Map<?, ?>) request.getValue().getBody();
        List<?> contents = (List<?>) body.get("contents");
        assertEquals("model", ((Map<?, ?>) contents.get(0)).get("role"));
        assertEquals("user", ((Map<?, ?>) contents.get(1)).get("role"));
        assertTrue(body.containsKey("systemInstruction"));
        assertTrue(body.containsKey("tools"));
        assertTrue(body.containsKey("safetySettings"));
        assertEquals("test-api-key", request.getValue().getHeaders().getFirst("x-goog-api-key"));
        assertTrue(((List<?>) body.get("safetySettings")).stream().allMatch(setting -> "BLOCK_MEDIUM_AND_ABOVE".equals(((Map<?, ?>) setting).get("threshold"))));
        assertTrue(body.containsKey("generationConfig"));
    }

    @Test
    void handlesNullAndEmptyHistoryWithoutCrashing() {
        when(config.getApiKey()).thenReturn(null);
        GeminiService service = new GeminiService(config, restTemplate);

        assertTrue(service.chatWithHistory("System", List.of()).contains("Skillnex AI Tutor"));
        assertTrue(service.chatWithHistory("System", List.of(), false).contains("Skillnex AI Tutor"));
    }

    private void useValidApiKey() {
        when(config.getApiKey()).thenReturn("test-api-key");
        when(config.getApiUrl()).thenReturn("gemini-endpoint");
    }

    private Map<String, Object> response(String text) {
        return Map.of("candidates", List.of(Map.of(
                "content", Map.of("parts", List.of(Map.of("text", text))))));
    }
}
