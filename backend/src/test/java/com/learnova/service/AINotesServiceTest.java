package com.learnova.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnova.dto.AINotesRequest;
import com.learnova.dto.AINotesResponse;
import com.learnova.model.AINote;
import com.learnova.repository.AINoteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AINotesServiceTest {

    @Mock
    private GeminiService geminiService;
    @Mock
    private AINoteRepository aiNoteRepository;
    private AINotesService aiNotesService;
    private ObjectMapper objectMapper;
    @Mock private EducationProfileService education;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        aiNotesService = new AINotesService(geminiService, aiNoteRepository, objectMapper, education);
    }

    @Test
    void generatesUnsavedNotesEvenForValidTopicIds() {
        when(geminiService.chat(any(String.class))).thenReturn("Generated notes");

        AINotesResponse response = aiNotesService.generateNotes(
                new AINotesRequest("Fractions", "Grade 8", "summary", "12"));

        assertEquals("Generated notes", response.getContent());
        assertEquals("summary", response.getNoteType());
        assertEquals("12", response.getTopicId());
        verify(aiNoteRepository, org.mockito.Mockito.never()).save(any(AINote.class));
    }

    @Test
    void supportsAllNotePromptTypesAndDoesNotPersistInvalidTopicIds() {
        when(geminiService.chat(any(String.class))).thenReturn("Notes");
        List<String> types = List.of("summary", "explanation", "key_points", "examples", "other");

        for (String type : types) {
            AINotesResponse response = aiNotesService.generateNotes(
                    new AINotesRequest("Fractions", "Grade 8", type, "invalid"));
            assertEquals("Notes", response.getContent());
            assertEquals(type, response.getNoteType());
        }

        verify(aiNoteRepository, org.mockito.Mockito.never()).save(any(AINote.class));
        verify(geminiService).chat(contains("Create a concise summary"));
        verify(geminiService).chat(contains("detailed, clear explanation"));
        verify(geminiService).chat(contains("numbered bullet points"));
        verify(geminiService).chat(contains("diverse, real-world examples"));
        verify(geminiService).chat(contains("comprehensive study notes"));
    }

    @Test
    void transformsExistingContentAndReturnsExistingNotes() {
        when(geminiService.chat(any(String.class))).thenReturn("Transformed");
        when(aiNoteRepository.findByTopicId(12L)).thenReturn(List.of());
        when(aiNoteRepository.findByGeneratedBy(3L)).thenReturn(List.of());

        assertEquals("simplified", aiNotesService.simplify("Text", "Grade 6").getNoteType());
        assertEquals("expanded", aiNotesService.expand("Text", "Grade 6").getNoteType());
        assertEquals("summary", aiNotesService.summarize("Text").getNoteType());
        assertEquals(List.of(), aiNotesService.getNotesForTopic(12L));
        assertEquals(List.of(), aiNotesService.getStudentNotes(3L));
    }

    @Test
    void notesUseSavedDepthOnlyWhenNoExplicitRevisionLevelIsProvided() {
        when(education.currentStudent()).thenReturn(java.util.Optional.of(new com.learnova.dto.EducationProfileResponse(
                com.learnova.model.LearnerEducationProfile.EducationLevel.SCHOOL, 8, null, null)));
        when(geminiService.chat(any(String.class))).thenReturn("Notes");
        aiNotesService.generateNotes(new AINotesRequest("Fractions", null, "explanation", null));
        verify(geminiService).chat(contains("school Grade 8"));
        aiNotesService.generateNotes(new AINotesRequest("Fractions", "Grade 6", "explanation", null));
        verify(geminiService).chat(contains("Grade 6"));
    }

    @Test
    void missingProfileUsesNeutralDepth() {
        when(geminiService.chat(any(String.class))).thenReturn("Notes");
        aiNotesService.generateNotes(new AINotesRequest("Fractions", "", "summary", null));
        verify(geminiService).chat(contains("general study"));
    }

    @Test
    void rejectsInvalidQuestionResponsesWithoutInventingFallbackQuestions() {
        when(geminiService.chat(any(String.class))).thenReturn("not JSON");
        assertThrows(com.learnova.exception.AcademicAiUnavailableException.class, () -> aiNotesService.generatePracticeQuestions(
                "Fractions", "Grade 8", 4, "medium", "Include examples"));
        verify(geminiService).chat(contains("Teacher instructions: Include examples"));
    }

    @Test
    void preservesValidJsonArrayFromAi() {
        String valid = "[{\"questionText\":\"Q\",\"optionA\":\"A\",\"optionB\":\"B\",\"optionC\":\"C\",\"optionD\":\"D\",\"correctOption\":\"A\",\"marks\":1}]";
        when(geminiService.chat(any(String.class))).thenReturn(valid);
        AINotesResponse response = aiNotesService.generatePracticeQuestions("Fractions", "Grade 8", 1, "easy", null);
        assertEquals(valid, response.getContent());
    }
}
