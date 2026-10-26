package com.learnova.service;

import com.learnova.dto.ChatRequest;
import com.learnova.dto.ChatResponse;
import com.learnova.model.Subject;
import com.learnova.model.Topic;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.TopicRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class AIAssistantService {

    private static final String SYSTEM_PROMPT =
        "You are Skillnex AI, a helpful and friendly study assistant for students. " +
        "Your role is to help users understand concepts clearly, solve problems step by step, " +
        "encourage curiosity, and make learning enjoyable. Always use simple, student-friendly language. " +
        "Keep answers concise yet complete. Use bullet points, numbered steps, or examples when helpful. " +
        "If a student seems frustrated, be encouraging and supportive. " +
        "You may use the Google Search tool for current or external facts. " +
        "When database context is provided, treat it as the source of truth for Skillnex subjects and materials. " +
        "Do not invent database facts. Clearly distinguish Skillnex context from web information, and mention when a web fact may have changed.";

    private final GeminiService geminiService;
    private final com.learnova.repository.SubjectMaterialRepository materialRepository;
    private final SubjectRepository subjectRepository;
    private final TopicRepository topicRepository;

    public AIAssistantService(GeminiService geminiService, com.learnova.repository.SubjectMaterialRepository materialRepository,
                              SubjectRepository subjectRepository, TopicRepository topicRepository) {
        this.geminiService = geminiService;
        this.materialRepository = materialRepository;
        this.subjectRepository = subjectRepository;
        this.topicRepository = topicRepository;
    }

    public ChatResponse chat(ChatRequest request, String role) {
        try {
            List<Map<String, String>> messages = new ArrayList<>();

            // Add history
            if (request.getHistory() != null) {
                messages.addAll(request.getHistory());
            }

            String userMessage = request.getMessage();
            String databaseContext = buildDatabaseContext();
            if (request.getSubjectContext() != null && !request.getSubjectContext().isEmpty()) {
                userMessage = "[Context: Student is studying " + request.getSubjectContext() + "] " + userMessage;
            }
            if (!databaseContext.isBlank()) {
                userMessage = "[Skillnex database context. Use this for platform-specific facts. " +
                    "If it does not answer the question, use Google Search when appropriate.]\n" +
                    databaseContext + "\n\nUser question: " + userMessage;
            }
            messages.add(Map.of("role", "user", "content",
                "[Authenticated role: " + role + "]\n" + userMessage));

            String reply = geminiService.chatWithHistory(rolePrompt(role), messages, true);
            ChatResponse response = new ChatResponse(reply, true, null);
            response.setSourceMode(databaseContext.isBlank() ? "web" : "database + web");
            return response;
        } catch (Exception e) {
            return new ChatResponse(null, false, "Failed to get AI response: " + e.getMessage());
        }
    }

    private String rolePrompt(String role) {
        String guidance;
        switch (role) {
            case "teacher":
                guidance = "For teachers, prioritize lesson planning, subject materials, question creation, " +
                    "exam design, assessment interpretation, and practical classroom strategies. Do not present " +
                    "student-private information or claim access to records not included in context.";
                break;
            case "admin":
                guidance = "For administrators, prioritize platform operations, curriculum oversight, reporting, " +
                    "teacher support, and safe policy-aware recommendations. Do not expose secrets or private user data.";
                break;
            case "student":
                guidance = "For students, explain concepts step by step, provide examples and practice, and encourage " +
                    "learning rather than simply doing graded work without explanation.";
                break;
            default:
                guidance = "Give general educational guidance and do not assume permissions or private data access.";
        }
        return SYSTEM_PROMPT + " The authenticated user role is " + role + ". " + guidance;
    }

    private String buildDatabaseContext() {
        StringBuilder context = new StringBuilder();
        List<Subject> subjects = subjectRepository.findAll();

        for (Subject subject : subjects) {
            context.append("Subject: ").append(subject.getName()).append('\n');
            if (subject.getDescription() != null) {
                context.append("Description: ").append(subject.getDescription()).append('\n');
            }
            List<Topic> topics = topicRepository.findBySubjectIdOrderByOrderIndex(subject.getId());
            if (!topics.isEmpty()) {
                context.append("Topics: ");
                topics.stream().limit(40).forEach(topic -> context.append(topic.getTitle()).append("; "));
                context.append('\n');
            }

            materialRepository.findBySubjectIdOrderByCreatedAtDesc(subject.getId()).stream()
                .limit(5)
                .forEach(material -> {
                    if (context.length() < 55_000) {
                        String text = material.getExtractedText() == null ? "" : material.getExtractedText();
                        int remaining = Math.min(text.length(), 4_000);
                        context.append("\nUploaded material: ").append(material.getTitle())
                            .append("\n").append(text, 0, remaining).append('\n');
                    }
                });
        }
        return context.substring(0, Math.min(context.length(), 60_000));
    }
}
