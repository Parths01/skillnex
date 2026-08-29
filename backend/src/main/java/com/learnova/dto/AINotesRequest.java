package com.learnova.dto;

public class AINotesRequest {
    private String topicName;
    private String gradeLevel;
    private String noteType;
    private String topicId;

    public AINotesRequest() {}

    public AINotesRequest(String topicName, String gradeLevel, String noteType, String topicId) {
        this.topicName = topicName;
        this.gradeLevel = gradeLevel;
        this.noteType = noteType;
        this.topicId = topicId;
    }

    public String getTopicName() { return topicName; }
    public void setTopicName(String topicName) { this.topicName = topicName; }

    public String getGradeLevel() { return gradeLevel; }
    public void setGradeLevel(String gradeLevel) { this.gradeLevel = gradeLevel; }

    public String getNoteType() { return noteType; }
    public void setNoteType(String noteType) { this.noteType = noteType; }

    public String getTopicId() { return topicId; }
    public void setTopicId(String topicId) { this.topicId = topicId; }
}
