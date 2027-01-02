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
    @Mock private CurriculumService curriculum;
    @Mock private EducationProfileService education;
    @Mock private AcademicResponseCache cache;
    @Mock private AcademicAnswerFeedbackService feedback;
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
    void providerUnavailableReturnsOnlyAuthenticRetrievedChapterWithCitation() {
        CurriculumService.Chapter match = new CurriculumService.Chapter("g6-fractions", 6, "Mathematics", "Fractions",
                "Fractions represent parts.", List.of("numerator"), "Use a numerator and denominator.", List.of(), List.of());
        when(curriculum.retrieve("Explain fractions", 6, null, null)).thenReturn(List.of(match));
        when(curriculum.context(List.of(match))).thenReturn("Authentic fraction material");
        when(curriculum.offlineExcerpt(List.of(match))).thenReturn("AI unavailable. Fractions represent parts. [g6-fractions]");
        when(geminiService.chatWithHistory(anyString(), anyList(), eq(false)))
                .thenThrow(new com.learnova.exception.AcademicAiUnavailableException());
        ChatRequest request = new ChatRequest("Explain fractions", null, null);
        request.setGrade(6);
        var response = assistantService.chat(request, "student");
        assertEquals("curriculum excerpt", response.getSourceMode());
        assertTrue(response.getReply().contains("Fractions represent parts"));
        assertEquals(match.citation(), response.getSources().getFirst());
    }

    @Test
    void policyRefusalNeverUsesCurriculumFallback() {
        CurriculumService.Chapter match = new CurriculumService.Chapter("g6-fractions", 6, "Mathematics", "Fractions",
                "Fractions represent parts.", List.of("numerator"), "Use a numerator and denominator.", List.of(), List.of());
        when(curriculum.retrieve("Explain fractions", null, null, null)).thenReturn(List.of(match));
        when(curriculum.context(List.of(match))).thenReturn("Authentic fraction material");
        when(geminiService.chatWithHistory(anyString(), anyList(), eq(false)))
                .thenThrow(new com.learnova.exception.AcademicAiPolicyException());
        assertThrows(AcademicAiPolicyException.class, () -> assistantService.chat(new ChatRequest("Explain fractions", null, null), "student"));
        verify(curriculum, never()).offlineExcerpt(anyList());
    }

    @Test
    void usesSavedSchoolGradeButAllowsExplicitRevisionChapterToOverride() {
        var profile = new com.learnova.dto.EducationProfileResponse(
                com.learnova.model.LearnerEducationProfile.EducationLevel.SCHOOL, 7, null, null);
        when(education.currentStudent()).thenReturn(Optional.of(profile));
        when(geminiService.chatWithHistory(anyString(), anyList(), eq(false))).thenReturn("Study answer");
        assistantService.chat(new ChatRequest("Explain fractions", null, null), "student");
        verify(curriculum).retrieve("Explain fractions", 7, null, null);
        verify(geminiService).chatWithHistory(anyString(), argThat(messages -> messages.getFirst().get("content").contains("school Grade 7")), eq(false));
        ChatRequest explicit = new ChatRequest("Explain fractions", null, null);
        explicit.setCurriculumId("g6-fractions");
        assistantService.chat(explicit, "student");
        verify(curriculum).retrieve("Explain fractions", null, null, "g6-fractions");
        verify(geminiService).chatWithHistory(anyString(), argThat(messages -> messages.getFirst().get("content").contains("explicit selected chapter or grade overrides")), eq(false));
    }

    @Test
    void higherEducationUsesDepthContextWithoutFabricatingCurriculumGrade() {
        var profile = new com.learnova.dto.EducationProfileResponse(
                com.learnova.model.LearnerEducationProfile.EducationLevel.POSTGRADUATE, null, "Computer Applications", 2);
        when(education.currentStudent()).thenReturn(Optional.of(profile));
        when(geminiService.chatWithHistory(anyString(), anyList(), eq(false))).thenReturn("Study answer");
        assistantService.chat(new ChatRequest("Explain relational databases", null, null), "student");
        verify(curriculum).retrieve("Explain relational databases", null, "POSTGRADUATE", null, null, null);
        verify(geminiService).chatWithHistory(anyString(), argThat(messages ->
                messages.getFirst().get("content").contains("postgraduate — Computer Applications, year 2")
                && messages.getFirst().get("content").contains("limited computer-science starter topics")
                && messages.getFirst().get("content").contains("not a complete or institution-specific syllabus")), eq(false));
    }

    @Test
    void cacheHitReturnsCitedStudyAnswerWithoutCallingGemini() {
        CurriculumService.Chapter chapter = new CurriculumService.Chapter("g6-fractions", 6, "Mathematics", "Fractions",
                "Fractions represent parts.", List.of("numerator"), "Use a numerator and denominator.", List.of(), List.of());
        var chapters = List.of(chapter);
        var key = new AcademicResponseCache.Key("scope", "exact", "semantic", true);
        when(curriculum.retrieve("Explain fractions", null, null, null)).thenReturn(chapters);
        when(cache.prepare("Explain fractions", null, null, null, null, false, false, false, chapters))
                .thenReturn(Optional.of(key));
        var answer = new AcademicResponseCache.CachedAnswer(1L, "Fractions represent parts of a whole.");
        when(cache.lookupResult(key)).thenReturn(new AcademicResponseCache.Lookup(answer, false));
        when(feedback.receiptFor(answer)).thenReturn("signed-receipt");
        var response = assistantService.chat(new ChatRequest("Explain fractions", null, null), "student");
        assertEquals("cached study answer", response.getSourceMode());
        assertEquals(chapter.citation(), response.getSources().getFirst());
        assertEquals("Fractions represent parts of a whole.", response.getReply());
        assertEquals("signed-receipt", response.getFeedbackReceipt());
        verifyNoInteractions(geminiService);
        verify(cache, never()).remember(any(), anyString());
    }

    @Test
    void aPolicyRefusalAfterCacheMissDoesNotStoreAnAnswer() {
        CurriculumService.Chapter chapter = new CurriculumService.Chapter("g6-fractions", 6, "Mathematics", "Fractions",
                "Fractions represent parts.", List.of("numerator"), "Use a numerator and denominator.", List.of(), List.of());
        var chapters = List.of(chapter);
        var key = new AcademicResponseCache.Key("scope", "exact", "semantic", true);
        when(curriculum.retrieve("Explain fractions", null, null, null)).thenReturn(chapters);
        when(curriculum.context(chapters)).thenReturn("Authentic curriculum text");
        when(cache.prepare("Explain fractions", null, null, null, null, false, false, false, chapters)).thenReturn(Optional.of(key));
        when(cache.lookupResult(key)).thenReturn(AcademicResponseCache.Lookup.miss());
        when(geminiService.chatWithHistory(anyString(), anyList(), eq(false))).thenThrow(new AcademicAiPolicyException());
        assertThrows(AcademicAiPolicyException.class, () -> assistantService.chat(new ChatRequest("Explain fractions", null, null), "student"));
        verify(cache, never()).remember(any(), anyString());
    }


    @Test
    void heldAnswerReturnsRealCuratedTextWithoutGenerationOrFeedback() {
        CurriculumService.Chapter chapter = new CurriculumService.Chapter("g6-fractions", 6, "Mathematics", "Fractions",
                "Fractions represent parts.", List.of("numerator"), "Use a numerator and denominator.", List.of(), List.of());
        var chapters = List.of(chapter);
        var key = new AcademicResponseCache.Key("scope", "exact", "semantic", true);
        when(curriculum.retrieve("Explain fractions", null, null, null)).thenReturn(chapters);
        when(cache.prepare("Explain fractions", null, null, null, null, false, false, false, chapters)).thenReturn(Optional.of(key));
        when(cache.lookupResult(key)).thenReturn(AcademicResponseCache.Lookup.held());
        when(curriculum.context(chapters)).thenReturn("Original fraction chapter excerpt.");
        var response = assistantService.chat(new ChatRequest("Explain fractions", null, null), "student");
        assertEquals("curriculum excerpt", response.getSourceMode());
        assertTrue(response.getReply().contains("potentially unreliable"));
        assertTrue(response.getReply().contains("Original fraction chapter excerpt."));
        assertEquals(chapter.citation(), response.getSources().getFirst());
        assertNull(response.getFeedbackReceipt());
        verifyNoInteractions(geminiService, feedback);
    }

    @Test
    void firstRealGroundedAnswerGetsFeedbackOnlyAfterSuccessfulSave() {
        CurriculumService.Chapter chapter = new CurriculumService.Chapter("g6-fractions", 6, "Mathematics", "Fractions",
                "Fractions represent parts.", List.of("numerator"), "Use a numerator and denominator.", List.of(), List.of());
        var chapters = List.of(chapter);
        var key = new AcademicResponseCache.Key("scope", "exact", "semantic", true);
        var answer = new AcademicResponseCache.CachedAnswer(1L, "Fractions represent parts.");
        when(curriculum.retrieve("Explain fractions", null, null, null)).thenReturn(chapters);
        when(cache.prepare("Explain fractions", null, null, null, null, false, false, false, chapters)).thenReturn(Optional.of(key));
        when(cache.lookupResult(key)).thenReturn(AcademicResponseCache.Lookup.miss());
        when(curriculum.context(chapters)).thenReturn("Original fraction chapter excerpt.");
        when(geminiService.chatWithHistory(anyString(), anyList(), eq(false))).thenReturn(answer.text());
        when(cache.remember(key, answer.text())).thenReturn(Optional.of(answer)).thenReturn(Optional.empty());
        when(feedback.receiptFor(answer)).thenReturn("signed-receipt");
        var request = new ChatRequest("Explain fractions", null, null);
        assertEquals("signed-receipt", assistantService.chat(request, "student").getFeedbackReceipt());
        assertNull(assistantService.chat(request, "student").getFeedbackReceipt());
        verify(feedback, times(1)).receiptFor(answer);
    }

    @Test
    void policyRejectsObviousOffTopicBeforeLookingUpContext() {
        ChatRequest request = new ChatRequest("Write me a love letter", null, null);
        assertThrows(AcademicAiPolicyException.class, () -> assistantService.chat(request, "student"));
        verifyNoInteractions(geminiService, subjectRepository, topicRepository);
    }
}
