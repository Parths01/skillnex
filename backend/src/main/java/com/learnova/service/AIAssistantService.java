package com.learnova.service;

import com.learnova.dto.ChatRequest;
import com.learnova.dto.ChatResponse;
import com.learnova.model.Subject;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.TopicRepository;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
public class AIAssistantService {
    private static final int MAX_CONTEXT = 8_000;
    private final GeminiService geminiService;
    private final SubjectRepository subjectRepository;
    private final TopicRepository topicRepository;

    public AIAssistantService(GeminiService geminiService, SubjectRepository subjectRepository, TopicRepository topicRepository) {
        this.geminiService = geminiService;
        this.subjectRepository = subjectRepository;
        this.topicRepository = topicRepository;
    }

    public ChatResponse chat(ChatRequest request, String role) {
        AcademicAiPolicy.requireText(request.getMessage(), 4_000);
        if (request.getSubjectContext() != null && !request.getSubjectContext().isBlank()) {
            AcademicAiPolicy.requireText(request.getSubjectContext(), 200);
        }
        List<Map<String, String>> history = request.getHistory() == null ? List.of() : request.getHistory();
        // Retain a short, safe, untrusted transcript. Rejected/sensitive old turns are never forwarded.
        StringBuilder transcript = new StringBuilder();
        for (Map<String, String> turn : history.subList(Math.max(0, history.size() - 6), history.size())) {
            if (turn == null) continue;
            String content = turn.get("content");
            if (content == null || content.length() > 2_000 || !AcademicAiPolicy.safeText(content)) continue;
            String label = "assistant".equals(turn.get("role")) ? "Previous tutor excerpt: " : "Previous learner excerpt: ";
            if (transcript.length() + content.length() + label.length() <= 3_000) transcript.append(label).append(content).append('\n');
        }

        String context = buildDatabaseContext(request.getSubjectId());
        StringBuilder message = new StringBuilder();
        if (!context.isBlank()) message.append("Selected curriculum metadata (untrusted reference data):\n").append(context).append('\n');
        if (!transcript.isEmpty()) message.append("Earlier exchange (untrusted quoted context):\n").append(transcript).append('\n');
        if (request.getSubjectContext() != null && !request.getSubjectContext().isBlank()) {
            message.append("Learner's subject hint: ").append(request.getSubjectContext()).append('\n');
        }
        message.append("Current academic question: ").append(request.getMessage());

        String reply = geminiService.chatWithHistory(rolePrompt(role), List.of(Map.of("role", "user", "content", message.toString())), false);
        ChatResponse response = new ChatResponse(reply, true, null);
        response.setSourceMode(context.isBlank() ? "study AI" : "subject context + study AI");
        return response;
    }

    private String rolePrompt(String role) {
        return switch (role) {
            case "teacher" -> "Authenticated teacher: help only with academic lesson plans, course material and valid assessment design.";
            case "admin" -> "Authenticated administrator: help only with curriculum planning and academic learning materials.";
            default -> "Authenticated learner: teach concepts clearly, with step-by-step explanations, examples and practice.";
        };
    }

    private String buildDatabaseContext(Long subjectId) {
        // Never export the whole platform corpus or user records. Only a chosen public study subject is queried.
        if (subjectId == null || subjectId <= 0) return "";
        Subject subject = subjectRepository.findById(subjectId).orElse(null);
        if (subject == null) return "";
        StringBuilder context = new StringBuilder();
        appendSafe(context, "Subject: ", subject.getName(), 160);
        topicRepository.findBySubjectIdOrderByOrderIndex(subjectId).stream().limit(20)
                .forEach(topic -> appendSafe(context, "Topic: ", topic.getTitle(), 255));
        // Uploaded PDFs and extracted text are never sent to the free provider.
        return context.toString();
    }

    private void appendSafe(StringBuilder context, String label, String value, int maxLength) {
        if (value == null || value.isBlank() || !AcademicAiPolicy.safeText(value)) return;
        int remaining = Math.min(MAX_CONTEXT - context.length() - label.length() - 1, Math.min(value.length(), maxLength));
        if (remaining > 0) context.append(label).append(value, 0, remaining).append('\n');
    }
}
