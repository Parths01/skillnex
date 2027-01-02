package com.learnova.service;

import com.learnova.dto.DoubtRequest;
import com.learnova.model.Doubt;
import com.learnova.repository.DoubtRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DoubtServiceTest {

    @Mock
    private DoubtRepository doubtRepository;
    @Mock
    private GeminiService geminiService;
    @Mock private CurriculumService curriculum;
    @Mock private EducationProfileService education;
    @Mock private AcademicResponseCache cache;
    @Mock private AcademicAnswerFeedbackService feedback;
    @Mock private com.learnova.repository.SubjectRepository subjects;
    @Mock private com.learnova.repository.EnrollmentRepository enrollments;
    @Mock private com.learnova.repository.ExamAttemptRepository attempts;
    @Mock private com.learnova.repository.NotificationRepository notifications;
    @InjectMocks
    private DoubtService doubtService;

    @Test
    void submitsDoubtWithAiAnswerAndFallsBackToOpenWhenAiIsUnavailable() {
        when(geminiService.chat(org.mockito.ArgumentMatchers.anyString()))
                .thenReturn("Try factoring the expression.")
                .thenReturn(null);
        when(doubtRepository.save(any(Doubt.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Doubt answered = doubtService.submitDoubt(new DoubtRequest(3L, 4L, "How do I factor?", null, "Math"));
        Doubt open = doubtService.submitDoubt(new DoubtRequest(3L, 4L, "Why?", null, null));

        assertEquals("Try factoring the expression.", answered.getAiAnswer());
        assertEquals("answered", answered.getStatus());
        assertEquals("open", open.getStatus());
        verify(doubtRepository, org.mockito.Mockito.times(2)).save(any(Doubt.class));
    }

    @Test
    void doubtRetrievalDefaultsToSavedGradeAndUsesOnlyAcademicStageContext() {
        when(education.currentStudent()).thenReturn(java.util.Optional.of(new com.learnova.dto.EducationProfileResponse(
                com.learnova.model.LearnerEducationProfile.EducationLevel.JUNIOR_COLLEGE, 12, null, null)));
        when(geminiService.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("Study answer");
        when(doubtRepository.save(any(Doubt.class))).thenAnswer(invocation -> invocation.getArgument(0));
        doubtService.submitDoubt(new DoubtRequest(3L, 4L, "How do I factor?", null, "Mathematics"));
        verify(curriculum).retrieve("How do I factor?", 12, "Mathematics", null);
        verify(geminiService).chat(org.mockito.ArgumentMatchers.contains("junior college Grade 12"));
    }

    @Test
    void cachedDoubtAnswerIsLabeledCitedAndAvoidsGemini() {
        var chapter = new CurriculumService.Chapter("g6-fractions", 6, "Mathematics", "Fractions",
                "Parts of a whole.", java.util.List.of("numerator"), "Use a numerator and denominator.", java.util.List.of(), java.util.List.of());
        var chapters = java.util.List.of(chapter);
        var key = new AcademicResponseCache.Key("scope", "exact", "semantic", true);
        when(curriculum.retrieve("Explain fractions", null, "Mathematics", null)).thenReturn(chapters);
        when(cache.prepare("Explain fractions", null, "Mathematics", null, null, false, false, false, chapters))
                .thenReturn(java.util.Optional.of(key));
        var answer = new AcademicResponseCache.CachedAnswer(1L, "Fractions represent parts of a whole.");
        when(cache.lookupResult(key)).thenReturn(new AcademicResponseCache.Lookup(answer, false));
        when(feedback.receiptFor(answer)).thenReturn("signed-receipt");
        when(curriculum.sourceLines(chapters)).thenReturn("\n\nStudy sources: Fractions [g6-fractions]");
        when(doubtRepository.save(any(Doubt.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Doubt response = doubtService.submitDoubt(new DoubtRequest(3L, null, "Explain fractions", null, "Mathematics"));
        org.junit.jupiter.api.Assertions.assertTrue(response.getAiAnswer().startsWith("Cached study answer"));
        assertEquals("signed-receipt", response.getFeedbackReceipt());
        org.junit.jupiter.api.Assertions.assertTrue(response.getAiAnswer().contains("Fractions [g6-fractions]"));
        org.mockito.Mockito.verifyNoInteractions(geminiService);
    }

    @Test
    void answersExistingDoubtAndReturnsEmptyForUnknownIds() {
        Doubt doubt = Doubt.builder().id(1L).studentId(3L).status("open").build();
        when(doubtRepository.findForAnswer(1L)).thenReturn(Optional.of(doubt));
        when(doubtRepository.findForAnswer(2L)).thenReturn(Optional.empty());
        when(doubtRepository.save(doubt)).thenReturn(doubt);

        assertEquals("answered", doubtService.answerDoubt(1L, "Use the distributive property.").orElseThrow().getStatus());
        assertEquals(Optional.empty(), doubtService.answerDoubt(2L, "No doubt"));
        assertEquals("Use the distributive property.", doubt.getTeacherAnswer());
        verify(notifications).save(any(com.learnova.model.Notification.class));
    }

    @Test
    void aiResolutionPreservesTeacherAnswerAndFailsClearlyWhenNoAnswerIsGenerated() {
        Doubt withTeacherAnswer = Doubt.builder().id(1L).question("Why?").teacherAnswer("Teacher reply").status("answered").build();
        Doubt withoutAnswer = Doubt.builder().id(2L).question("Why?").build();
        when(doubtRepository.findById(1L)).thenReturn(Optional.of(withTeacherAnswer));
        when(doubtRepository.findById(2L)).thenReturn(Optional.of(withoutAnswer));
        when(geminiService.chat(org.mockito.ArgumentMatchers.anyString())).thenReturn("AI reply").thenReturn(" ");
        Doubt solved = doubtService.solveWithAI(1L).orElseThrow();

        assertEquals("AI reply", solved.getAiAnswer());
        assertEquals("answered", solved.getStatus());
        assertThrows(com.learnova.exception.AcademicAiUnavailableException.class, () -> doubtService.solveWithAI(2L));
        assertEquals(null, withTeacherAnswer.getAiAnswer());
        org.mockito.Mockito.verify(doubtRepository, org.mockito.Mockito.never()).save(any(Doubt.class));
    }

    @Test
    void delegatesDoubtQueries() {
        when(doubtRepository.findAll()).thenReturn(List.of());
        when(doubtRepository.findByStudentId(3L)).thenReturn(List.of());

        assertEquals(List.of(), doubtService.getAllDoubts());
        assertEquals(List.of(), doubtService.getStudentDoubts(3L));
        assertEquals(Optional.empty(), doubtService.getDoubt(4L));
    }
}
