package com.learnova.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class DoubtRequest {
    private Long studentId;
    @Positive
    private Long subjectId;
    @NotBlank
    @Size(max = 4000)
    private String question;
    @Size(max = 2048)
    private String imageUrl;
    @Size(max = 120)
    private String subjectName;
    @jakarta.validation.constraints.Min(1)
    @jakarta.validation.constraints.Max(12)
    private Integer grade;
    @Size(max = 180)
    private String curriculumId;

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
    public Integer getGrade() { return grade; }
    public void setGrade(Integer grade) { this.grade = grade; }
    public String getCurriculumId() { return curriculumId; }
    public void setCurriculumId(String curriculumId) { this.curriculumId = curriculumId; }
}
