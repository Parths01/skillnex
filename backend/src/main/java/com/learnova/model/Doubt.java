package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "doubts")
public class Doubt {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id")
    private Long studentId;

    @Column(name = "subject_id")
    private Long subjectId;

    @Column(name = "subject_name")
    private String subjectName;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String question;

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "ai_answer", columnDefinition = "TEXT")
    private String aiAnswer;

    @Column(name = "teacher_answer", columnDefinition = "TEXT")
    private String teacherAnswer;

    private String status = "open"; // open, answered
    // Return one receipt with a just-submitted eligible doubt. Never persist it in private doubt history.
    @Transient
    private String feedbackReceipt;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public Doubt() {}

    public Doubt(Long id, Long studentId, Long subjectId, String subjectName, String question, String imageUrl, String aiAnswer, String teacherAnswer, String status, LocalDateTime createdAt) {
        this.id = id;
        this.studentId = studentId;
        this.subjectId = subjectId;
        this.subjectName = subjectName;
        this.question = question;
        this.imageUrl = imageUrl;
        this.aiAnswer = aiAnswer;
        this.teacherAnswer = teacherAnswer;
        this.status = status != null ? status : "open";
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public static DoubtBuilder builder() {
        return new DoubtBuilder();
    }

    public static class DoubtBuilder {
        private Long id;
        private Long studentId;
        private Long subjectId;
        private String subjectName;
        private String question;
        private String imageUrl;
        private String aiAnswer;
        private String teacherAnswer;
        private String status = "open";
        private LocalDateTime createdAt = LocalDateTime.now();

        public DoubtBuilder id(Long id) { this.id = id; return this; }
        public DoubtBuilder studentId(Long studentId) { this.studentId = studentId; return this; }
        public DoubtBuilder subjectId(Long subjectId) { this.subjectId = subjectId; return this; }
        public DoubtBuilder subjectName(String subjectName) { this.subjectName = subjectName; return this; }
        public DoubtBuilder question(String question) { this.question = question; return this; }
        public DoubtBuilder imageUrl(String imageUrl) { this.imageUrl = imageUrl; return this; }
        public DoubtBuilder aiAnswer(String aiAnswer) { this.aiAnswer = aiAnswer; return this; }
        public DoubtBuilder teacherAnswer(String teacherAnswer) { this.teacherAnswer = teacherAnswer; return this; }
        public DoubtBuilder status(String status) { this.status = status; return this; }
        public DoubtBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public Doubt build() {
            return new Doubt(id, studentId, subjectId, subjectName, question, imageUrl, aiAnswer, teacherAnswer, status, createdAt);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }

    public String getSubjectName() { return subjectName; }
    public void setSubjectName(String subjectName) { this.subjectName = subjectName; }

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }

    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }

    public String getAiAnswer() { return aiAnswer; }
    public void setAiAnswer(String aiAnswer) { this.aiAnswer = aiAnswer; }

    public String getTeacherAnswer() { return teacherAnswer; }
    public void setTeacherAnswer(String teacherAnswer) { this.teacherAnswer = teacherAnswer; }

    public String getFeedbackReceipt() { return feedbackReceipt; }
    public void setFeedbackReceipt(String receipt) { this.feedbackReceipt = receipt; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
