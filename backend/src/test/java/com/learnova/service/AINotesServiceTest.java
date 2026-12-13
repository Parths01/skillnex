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

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        aiNotesService = new AINotesService(geminiService, aiNoteRepository, objectMapper);
    }

    @Test
    void generatesAndPersistsNotesForValidTopicIds() {
        when(geminiService.chat(any(String.class))).thenReturn("Generated notes");

        AINotesResponse response = aiNotesService.generateNotes(
                new AINotesRequest("Fractions", "Grade 8", "summary", "12"));

        assertEquals("Generated notes", response.getContent());
        assertEquals("summary", response.getNoteType());
        assertEquals("12", response.getTopicId());
        verify(aiNoteRepository).save(any(AINote.class));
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
    void fallsBackToStructuredQuestionsWhenAiDoesNotReturnJsonArray() throws Exception {
        when(geminiService.chat(any(String.class))).thenReturn("not JSON");

        AINotesResponse response = aiNotesService.generatePracticeQuestions(
                "Fractions", "Grade 8", 4, "medium", "Include examples");

        var questions = objectMapper.readTree(response.getContent());
        assertEquals("practice_questions", response.getNoteType());
        assertEquals(4, questions.size());
        assertEquals("A", questions.get(0).get("correctOption").asText());
        verify(geminiService).chat(contains("Teacher instructions: Include examples"));
    }

    @Test
    void preservesValidJsonArrayFromAi() {
        when(geminiService.chat(any(String.class))).thenReturn("[{\"questionText\":\"Q\"}]");

        AINotesResponse response = aiNotesService.generatePracticeQuestions(
                "Fractions", "Grade 8", 1, "easy", null);

        assertEquals("[{\"questionText\":\"Q\"}]", response.getContent());
    }
}
