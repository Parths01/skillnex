package com.learnova.service;

import com.learnova.dto.ChatRequest;
import com.learnova.dto.ChatResponse;
import com.learnova.model.Subject;
import com.learnova.model.SubjectMaterial;
import com.learnova.model.Topic;
import com.learnova.repository.SubjectMaterialRepository;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.TopicRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AIAssistantServiceTest {

    @Mock
    private GeminiService geminiService;
    @Mock
    private SubjectMaterialRepository materialRepository;
    @Mock
    private SubjectRepository subjectRepository;
    @Mock
    private TopicRepository topicRepository;
    @InjectMocks
    private AIAssistantService assistantService;

    @Test
    void includesHistoryAndAuthenticatedRoleAndSelectsWebSourceWithoutDatabaseContext() {
        when(subjectRepository.findAll()).thenReturn(List.of());
        when(geminiService.chatWithHistory(anyString(), anyList(), eq(true))).thenReturn("Helpful answer");
        ChatRequest request = new ChatRequest("Explain fractions", List.of(Map.of("role", "user", "content", "Earlier")), null);

        ChatResponse response = assistantService.chat(request, "student");

        assertTrue(response.isSuccess());
        assertEquals("Helpful answer", response.getReply());
        assertEquals("web", response.getSourceMode());
        verify(geminiService).chatWithHistory(
                org.mockito.ArgumentMatchers.contains("authenticated user role is student"),
                org.mockito.ArgumentMatchers.argThat(messages ->
                        messages.size() == 2 && messages.get(1).get("content").contains("[Authenticated role: student]")),
                eq(true));
    }

    @Test
    void addsSubjectTopicsAndBoundedUploadedMaterialToDatabaseContext() {
        Subject subject = Subject.builder().id(4L).name("Science").description("Core science").build();
        Topic topic = Topic.builder().id(5L).subjectId(4L).title("Motion").build();
        SubjectMaterial material = new SubjectMaterial(4L, 5L, "Lesson", "lesson.txt", "x".repeat(4_200), 7L);
        when(subjectRepository.findAll()).thenReturn(List.of(subject));
        when(topicRepository.findBySubjectIdOrderByOrderIndex(4L)).thenReturn(List.of(topic));
        when(materialRepository.findBySubjectIdOrderByCreatedAtDesc(4L)).thenReturn(List.of(material));
        AtomicReference<List<Map<String, String>>> capturedMessages = new AtomicReference<>();
        org.mockito.Mockito.doAnswer(invocation -> {
            capturedMessages.set(invocation.getArgument(1));
            return "Answer";
        }).when(geminiService).chatWithHistory(anyString(), anyList(), eq(true));

        ChatResponse response = assistantService.chat(
                new ChatRequest("What is motion?", null, "Science"), "teacher");

        String contextMessage = capturedMessages.get().get(0).get("content");
        assertEquals("database + web", response.getSourceMode());
        assertTrue(contextMessage.contains("Subject: Science"));
        assertTrue(contextMessage.contains("Topics: Motion"));
        assertTrue(contextMessage.contains("Student is studying Science"));
        assertEquals(4_000, contextMessage.split("Uploaded material: Lesson\\n", 2)[1]
                .split("\\n", 2)[0].length());
        verify(geminiService).chatWithHistory(
                org.mockito.ArgumentMatchers.contains("For teachers, prioritize lesson planning"),
                anyList(), eq(true));
    }

    @Test
    void reportsAiFailuresAsUnsuccessfulResponses() {
        when(subjectRepository.findAll()).thenReturn(List.of());
        when(geminiService.chatWithHistory(anyString(), anyList(), eq(true)))
                .thenThrow(new IllegalStateException("AI unavailable"));

        ChatResponse response = assistantService.chat(new ChatRequest("Help", null, null), "unknown");

        assertFalse(response.isSuccess());
        assertTrue(response.getError().contains("AI unavailable"));
    }
}
