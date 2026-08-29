package com.learnova.dto;

public class DoubtRequest {
    private Long studentId;
    private Long subjectId;
    private String question;
    private String imageUrl;
    private String subjectName;

    public DoubtRequest() {}

    public DoubtRequest(Long studentId, Long subjectId, String question, String imageUrl, String subjectName) {
        this.studentId = studentId;
        this.subjectId = subjectId;
        this.question = question;
        this.imageUrl = imageUrl;
        this.subjectName = subjectName;
    }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }
}
