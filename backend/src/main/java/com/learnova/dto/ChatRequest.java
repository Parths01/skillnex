package com.learnova.dto;

import java.util.List;
import java.util.Map;

public class ChatRequest {
    private String message;
    private List<Map<String, String>> history;
    private String subjectContext;
    private Long subjectId;

    public ChatRequest() {}

    public ChatRequest(String message, List<Map<String, String>> history, String subjectContext) {
        this.message = message;
        this.history = history;
        this.subjectContext = subjectContext;
    }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public List<Map<String, String>> getHistory() { return history; }
    public void setHistory(List<Map<String, String>> history) { this.history = history; }

    public String getSubjectContext() { return subjectContext; }
    public void setSubjectContext(String subjectContext) { this.subjectContext = subjectContext; }

    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }
}
