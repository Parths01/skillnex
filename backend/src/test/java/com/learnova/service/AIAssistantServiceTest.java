package com.learnova.service;

import com.learnova.dto.ChatRequest;
import com.learnova.dto.ChatResponse;
import com.learnova.exception.AcademicAiPolicyException;
import com.learnova.model.Subject;
import com.learnova.model.Topic;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.TopicRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AIAssistantServiceTest {
    @Mock private GeminiService geminiService;
    @Mock private SubjectRepository subjectRepository;
    @Mock private TopicRepository topicRepository;
    @InjectMocks private AIAssistantService assistantService;

    @Test
    void unscopedRequestDoesNotExportDatabaseContextOrSensitiveHistory() {
        when(geminiService.chatWithHistory(anyString(), anyList(), eq(false))).thenReturn("Helpful answer");
        ChatResponse response = assistantService.chat(new ChatRequest("Explain fractions",
                List.of(Map.of("role", "user", "content", "Earlier fraction example"),
                        Map.of("role", "user", "content", "Private email person@gmail.com")), null), "student");

        assertTrue(response.isSuccess());
        assertEquals("Helpful answer", response.getReply());
        assertEquals("study AI", response.getSourceMode());
        verifyNoInteractions(subjectRepository, topicRepository);
        verify(geminiService).chatWithHistory(contains("Authenticated learner"), argThat(messages ->
                messages.size() == 1 && messages.get(0).get("content").contains("Earlier fraction example")
                        && !messages.get(0).get("content").contains("gmail.com")), eq(false));
    }

    @Test
    void onlySelectedSubjectTitlesAndTopicsAreIncluded() {
        Subject subject = Subject.builder().id(4L).name("Science").description("Core science").build();
        Topic topic = Topic.builder().id(5L).subjectId(4L).title("Motion").build();
        when(subjectRepository.findById(4L)).thenReturn(Optional.of(subject));
        when(topicRepository.findBySubjectIdOrderByOrderIndex(4L)).thenReturn(List.of(topic));
        AtomicReference<List<Map<String, String>>> capturedMessages = new AtomicReference<>();
        when(geminiService.chatWithHistory(anyString(), anyList(), eq(false))).thenAnswer(invocation -> {
            capturedMessages.set(invocation.getArgument(1));
            return "Answer";
        });
        ChatRequest request = new ChatRequest("What is motion?", null, "Science");
        request.setSubjectId(4L);
        ChatResponse response = assistantService.chat(request, "teacher");
        String message = capturedMessages.get().get(0).get("content");
        assertEquals("subject context + study AI", response.getSourceMode());
        assertTrue(message.contains("Subject: Science"));
        assertTrue(message.contains("Topic: Motion"));
        assertFalse(message.contains("Core science"));
        assertFalse(message.contains("Uploaded study excerpt"));
        assertFalse(message.contains("gmail.com"));
        verify(subjectRepository, never()).findAll();
    }

    @Test
    void policyRejectsObviousOffTopicBeforeLookingUpContext() {
        ChatRequest request = new ChatRequest("Write me a love letter", null, null);
        assertThrows(AcademicAiPolicyException.class, () -> assistantService.chat(request, "student"));
        verifyNoInteractions(geminiService, subjectRepository, topicRepository);
    }
}
