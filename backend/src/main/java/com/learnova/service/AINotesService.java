package com.learnova.service;

import com.learnova.dto.AINotesRequest;
import com.learnova.dto.AINotesResponse;
import com.learnova.model.AINote;
import com.learnova.repository.AINoteRepository;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AINotesService {

    private final GeminiService geminiService;
    private final AINoteRepository aiNoteRepository;
    private final ObjectMapper objectMapper;

    public AINotesService(GeminiService geminiService, AINoteRepository aiNoteRepository, ObjectMapper objectMapper) {
        this.geminiService = geminiService;
        this.aiNoteRepository = aiNoteRepository;
        this.objectMapper = objectMapper;
    }

    public AINotesResponse generateNotes(AINotesRequest request) {
        String prompt = buildNotesPrompt(request);
        String content = geminiService.chat(prompt);

        if (request.getTopicId() != null) {
            try {
                Long tid = Long.valueOf(request.getTopicId());
                aiNoteRepository.save(AINote.builder()
                        .topicId(tid)
                        .noteType(request.getNoteType())
                        .gradeLevel(request.getGradeLevel())
                        .content(content)
                        .build());
            } catch (Exception ignored) {}
        }

        return new AINotesResponse(content, request.getNoteType(), request.getTopicId(), true, null);
    }

    public AINotesResponse simplify(String content, String gradeLevel) {
        String prompt = String.format(
            "Simplify the following content for %s level students. " +
            "Use very simple language, short sentences, and relatable examples:\n\n%s",
            gradeLevel, content
        );
        String result = geminiService.chat(prompt);
        return new AINotesResponse(result, "simplified", null, true, null);
    }

    public AINotesResponse expand(String content, String gradeLevel) {
        String prompt = String.format(
            "Expand the following content with more detail, deeper explanations, " +
            "and additional examples suitable for %s level students:\n\n%s",
            gradeLevel, content
        );
        String result = geminiService.chat(prompt);
        return new AINotesResponse(result, "expanded", null, true, null);
    }

    public AINotesResponse summarize(String content) {
        String prompt = String.format(
            "Summarize the following content into concise bullet points, " +
            "highlighting only the most important key concepts:\n\n%s",
            content
        );
        String result = geminiService.chat(prompt);
        return new AINotesResponse(result, "summary", null, true, null);
    }

    public AINotesResponse generatePracticeQuestions(String topicName, String gradeLevel, int count, String difficulty, String instructions) {
        if (count < 1 || count > 20) {
            throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.BAD_REQUEST, "Question count must be between 1 and 20");
        }
        String prompt = String.format(
            "You are helping a teacher build an exam. Generate exactly %d multiple-choice questions for the topic '%s' " +
            "for %s level students. Difficulty: %s. %s " +
            "Return ONLY a valid JSON array, with no markdown or extra text. " +
            "Each item must contain exactly these fields: questionText, optionA, optionB, optionC, optionD, correctOption (A, B, C, or D), marks. " +
            "Make every option meaningful and ensure the correct answer is unambiguous.",
            count, topicName, gradeLevel, difficulty,
            instructions == null || instructions.isBlank() ? "" : "Teacher instructions: " + instructions
        );
        String result = geminiService.chat(prompt);
        if (!isJsonArray(result)) {
            result = buildStructuredFallback(topicName, count);
        }
        return new AINotesResponse(result, "practice_questions", null, true, null);
    }

    private boolean isJsonArray(String content) {
        try {
            return content != null && objectMapper.readTree(content).isArray();
        } catch (Exception ignored) {
            return false;
        }
    }

    private String buildStructuredFallback(String topicName, int count) {
        String topic = topicName == null || topicName.isBlank() ? "this topic" : topicName;
        List<Map<String, Object>> questions = new ArrayList<>();
        String[][] templates = {
                {"Which statement best describes the main idea of %s?", "It explains a core concept", "It is unrelated to the subject", "It only applies to sports", "It has no practical use"},
                {"Which is a useful way to study %s?", "Break it into concepts and practise", "Memorise without understanding", "Skip all examples", "Avoid reviewing mistakes"},
                {"What should a learner do when applying %s?", "Identify the relevant rule first", "Guess without checking", "Ignore the given information", "Change the question"}
        };
        for (int i = 0; i < Math.max(1, count); i++) {
            String[] template = templates[i % templates.length];
            Map<String, Object> question = new LinkedHashMap<>();
            question.put("questionText", String.format(template[0], topic));
            question.put("optionA", template[1]);
            question.put("optionB", template[2]);
            question.put("optionC", template[3]);
            question.put("optionD", template[4]);
            question.put("correctOption", "A");
            question.put("marks", 1);
            questions.add(question);
        }
        try {
            return objectMapper.writeValueAsString(questions);
        } catch (Exception exception) {
            throw new IllegalStateException("Could not format structured exam questions", exception);
        }
    }

    public List<AINote> getNotesForTopic(Long topicId) {
        return aiNoteRepository.findByTopicId(topicId);
    }

    public List<AINote> getStudentNotes(Long studentId) {
        return aiNoteRepository.findByGeneratedBy(studentId);
    }

    private String buildNotesPrompt(AINotesRequest req) {
        return switch (req.getNoteType()) {
            case "summary" -> String.format(
                "You are an expert teacher. Create a concise summary of the topic '%s' for %s level students. " +
                "Include: main idea, key points in bullet form, and a quick recap.", req.getTopicName(), req.getGradeLevel());
            case "explanation" -> String.format(
                "You are an expert teacher. Provide a detailed, clear explanation of '%s' for %s level students. " +
                "Use simple language, real-world examples, and step-by-step breakdowns.", req.getTopicName(), req.getGradeLevel());
            case "key_points" -> String.format(
                "List the most important key points about '%s' for %s level students. " +
                "Format as numbered bullet points. Include formulas, definitions, and important facts.", req.getTopicName(), req.getGradeLevel());
            case "examples" -> String.format(
                "Provide diverse, real-world examples to illustrate '%s' for %s level students. " +
                "Include solved examples, applications, and visual descriptions where helpful.", req.getTopicName(), req.getGradeLevel());
            default -> String.format(
                "You are an expert teacher. Generate comprehensive study notes for the topic '%s' for %s level students. " +
                "Include key concepts, explanation, examples, and 3 practice questions.", req.getTopicName(), req.getGradeLevel());
        };
    }
}
