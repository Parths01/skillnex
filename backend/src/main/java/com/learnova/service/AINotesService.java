package com.learnova.service;

import com.learnova.dto.AINotesRequest;
import com.learnova.dto.AINotesResponse;
import org.springframework.stereotype.Service;

@Service
public class AINotesService {

    private final GeminiService geminiService;

    public AINotesService(GeminiService geminiService) {
        this.geminiService = geminiService;
    }

    public AINotesResponse generateNotes(AINotesRequest request) {
        String prompt = buildNotesPrompt(request);
        String content = geminiService.chat(prompt);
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

    public AINotesResponse generatePracticeQuestions(String topicName, String gradeLevel, int count) {
        String prompt = String.format(
            "Generate %d practice questions for the topic '%s' suitable for %s level students. " +
            "Include a mix of multiple choice and short answer questions. " +
            "Format each question clearly and provide answers at the end.",
            count, topicName, gradeLevel
        );
        String result = geminiService.chat(prompt);
        return new AINotesResponse(result, "practice_questions", null, true, null);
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
