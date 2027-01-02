package com.learnova.service;

import com.learnova.dto.AINotesRequest;
import com.learnova.dto.AINotesResponse;
import com.learnova.model.AINote;
import com.learnova.repository.AINoteRepository;
import org.springframework.stereotype.Service;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;

@Service
public class AINotesService {

    private final GeminiService geminiService;
    private final AINoteRepository aiNoteRepository;
    private final ObjectMapper objectMapper;
    private final EducationProfileService education;

    public AINotesService(GeminiService geminiService, AINoteRepository aiNoteRepository, ObjectMapper objectMapper, EducationProfileService education) {
        this.geminiService = geminiService;
        this.aiNoteRepository = aiNoteRepository;
        this.objectMapper = objectMapper;
        this.education = education;
    }

    public AINotesResponse generateNotes(AINotesRequest request) {
        AcademicAiPolicy.requireText(request.getTopicName(), 1000);
        String depth = resolveDepth(request.getGradeLevel());
        AcademicAiPolicy.requireText(request.getNoteType(), 100);
        String prompt = buildNotesPrompt(request, depth);
        String content = geminiService.chat(prompt);

        if (request.getTopicId() != null) {
            try {
                Long tid = Long.valueOf(request.getTopicId());
                aiNoteRepository.save(AINote.builder()
                        .topicId(tid)
                        .noteType(request.getNoteType())
                        .gradeLevel(depth)
                        .content(content)
                        .build());
            } catch (Exception ignored) {}
        }

        return new AINotesResponse(content, request.getNoteType(), request.getTopicId(), true, null);
    }

    public AINotesResponse simplify(String content, String gradeLevel) {
        AcademicAiPolicy.requireText(content, 12_000);
        gradeLevel = resolveDepth(gradeLevel);
        String prompt = String.format(
            "Simplify the following content for %s level students. " +
            "Use very simple language, short sentences, and relatable examples:\n\n%s",
            gradeLevel, content
        );
        String result = geminiService.chat(prompt);
        return new AINotesResponse(result, "simplified", null, true, null);
    }

    public AINotesResponse expand(String content, String gradeLevel) {
        AcademicAiPolicy.requireText(content, 12_000);
        gradeLevel = resolveDepth(gradeLevel);
        String prompt = String.format(
            "Expand the following content with more detail, deeper explanations, " +
            "and additional examples suitable for %s level students:\n\n%s",
            gradeLevel, content
        );
        String result = geminiService.chat(prompt);
        return new AINotesResponse(result, "expanded", null, true, null);
    }

    public AINotesResponse summarize(String content) {
        AcademicAiPolicy.requireText(content, 12_000);
        String prompt = String.format(
            "Summarize the following study content for " + resolveDepth(null) + " level students into concise bullet points, " +
            "highlighting only the most important key concepts:\n\n%s",
            content
        );
        String result = geminiService.chat(prompt);
        return new AINotesResponse(result, "summary", null, true, null);
    }

    public AINotesResponse generatePracticeQuestions(String topicName, String gradeLevel, int count, String difficulty, String instructions) {
        AcademicAiPolicy.requireText(topicName, 1000);
        gradeLevel = resolveDepth(gradeLevel);
        AcademicAiPolicy.requireText(difficulty, 100);
        if (instructions != null && !instructions.isBlank()) AcademicAiPolicy.requireText(instructions, 2_000);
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
        if (result != null && result.strip().startsWith("```")) {
            result = result.strip().replaceFirst("^```(?:json)?\\s*", "").replaceFirst("\\s*```$", "");
        }
        if (!isValidQuestionArray(result, count)) throw new com.learnova.exception.AcademicAiUnavailableException();
        return new AINotesResponse(result, "practice_questions", null, true, null);
    }

    private boolean isValidQuestionArray(String content, int count) {
        try {
            var items = objectMapper.readTree(content);
            if (!items.isArray() || items.size() != count) return false;
            for (var item : items) {
                if (!item.isObject()) return false;
                for (String key : List.of("questionText", "optionA", "optionB", "optionC", "optionD", "correctOption")) {
                    if (!item.path(key).isTextual() || item.path(key).asText().isBlank()) return false;
                }
                if (!List.of("A", "B", "C", "D").contains(item.path("correctOption").asText())
                        || !item.path("marks").isIntegralNumber() || item.path("marks").asInt() <= 0) return false;
            }
            return true;
        } catch (Exception ignored) {
            return false;
        }
    }

    public List<AINote> getNotesForTopic(Long topicId) {
        return aiNoteRepository.findByTopicId(topicId);
    }

    public List<AINote> getStudentNotes(Long studentId) {
        return aiNoteRepository.findByGeneratedBy(studentId);
    }

    private String resolveDepth(String requested) {
        if (requested != null && !requested.isBlank() && !requested.equalsIgnoreCase("general")
                && !requested.equalsIgnoreCase("Use profile default")) {
            AcademicAiPolicy.requireText(requested, 100);
            return requested.strip();
        }
        // Optional profile stage/course is user-controlled study context, never a system instruction.
        var profile = education.currentStudent().orElse(null);
        String depth = EducationProfileService.depthLabel(profile);
        return depth == null ? "general study" : depth;
    }

    private String buildNotesPrompt(AINotesRequest req, String depth) {
        return switch (req.getNoteType()) {
            case "summary" -> String.format(
                "You are an expert teacher. Create a concise summary of the topic '%s' for %s level students. " +
                "Include: main idea, key points in bullet form, and a quick recap.", req.getTopicName(), depth);
            case "explanation" -> String.format(
                "You are an expert teacher. Provide a detailed, clear explanation of '%s' for %s level students. " +
                "Use simple language, real-world examples, and step-by-step breakdowns.", req.getTopicName(), depth);
            case "key_points" -> String.format(
                "List the most important key points about '%s' for %s level students. " +
                "Format as numbered bullet points. Include formulas, definitions, and important facts.", req.getTopicName(), depth);
            case "examples" -> String.format(
                "Provide diverse, real-world examples to illustrate '%s' for %s level students. " +
                "Include solved examples, applications, and visual descriptions where helpful.", req.getTopicName(), depth);
            default -> String.format(
                "You are an expert teacher. Generate comprehensive study notes for the topic '%s' for %s level students. " +
                "Include key concepts, explanation, examples, and 3 practice questions.", req.getTopicName(), depth);
        };
    }
}
