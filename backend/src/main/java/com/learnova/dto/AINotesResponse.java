package com.learnova.dto;

public class AINotesResponse {
    private String content;
    private String noteType;
    private String topicId;
    private boolean success;
    private String error;

    public AINotesResponse() {}

    public AINotesResponse(String content, String noteType, String topicId, boolean success, String error) {
        this.content = content;
        this.noteType = noteType;
        this.topicId = topicId;
        this.success = success;
        this.error = error;
    }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getNoteType() { return noteType; }
    public void setNoteType(String noteType) { this.noteType = noteType; }

    public String getTopicId() { return topicId; }
    public void setTopicId(String topicId) { this.topicId = topicId; }

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
}
