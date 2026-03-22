package com.learnova.dto;

import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
public class ChatRequest {
    private String message;
    private List<Map<String, String>> history; // Each: {role: "user"/"assistant", content: "..."}
    private String subjectContext; // optional subject name for context
}
