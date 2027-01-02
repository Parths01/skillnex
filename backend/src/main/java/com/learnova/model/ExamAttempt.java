package com.learnova.model;

import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import java.time.LocalDateTime;

@Entity
@Table(name = "exam_attempts")
public class ExamAttempt {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "exam_id")
    private Long examId;

    @Column(name = "student_id")
    private Long studentId;

    private Integer score;

    @Column(name = "started_at")
    private LocalDateTime startedAt = LocalDateTime.now();

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    private String status = "in_progress"; // in_progress, completed, terminated, expired

    @Transient
    private Boolean proctored;

    public Boolean getProctored() { return proctored; }
    public void setProctored(Boolean proctored) { this.proctored = proctored; }

    @Column(name = "deadline_at")
    private LocalDateTime deadlineAt;

    @Column(name = "review_json", columnDefinition = "TEXT")
    @JsonIgnore
    private String reviewJson;

    @Column(name = "termination_reason")
    private String terminationReason;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public ExamAttempt() {}

    public ExamAttempt(Long id, Long examId, Long studentId, Integer score, LocalDateTime startedAt, LocalDateTime completedAt, String status, String terminationReason, LocalDateTime createdAt) {
        this.id = id;
        this.examId = examId;
        this.studentId = studentId;
        this.score = score;
        this.startedAt = startedAt != null ? startedAt : LocalDateTime.now();
        this.completedAt = completedAt;
        this.status = status != null ? status : "in_progress";
        this.terminationReason = terminationReason;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public static ExamAttemptBuilder builder() {
        return new ExamAttemptBuilder();
    }

    public static class ExamAttemptBuilder {
        private Long id;
        private Long examId;
        private Long studentId;
        private Integer score;
        private LocalDateTime startedAt = LocalDateTime.now();
        private LocalDateTime completedAt;
        private String status = "in_progress";
        private String terminationReason;
        private LocalDateTime createdAt = LocalDateTime.now();

        public ExamAttemptBuilder id(Long id) { this.id = id; return this; }
        public ExamAttemptBuilder examId(Long examId) { this.examId = examId; return this; }
        public ExamAttemptBuilder studentId(Long studentId) { this.studentId = studentId; return this; }
        public ExamAttemptBuilder score(Integer score) { this.score = score; return this; }
        public ExamAttemptBuilder startedAt(LocalDateTime startedAt) { this.startedAt = startedAt; return this; }
        public ExamAttemptBuilder completedAt(LocalDateTime completedAt) { this.completedAt = completedAt; return this; }
        public ExamAttemptBuilder status(String status) { this.status = status; return this; }
        public ExamAttemptBuilder terminationReason(String terminationReason) { this.terminationReason = terminationReason; return this; }
        public ExamAttemptBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public ExamAttempt build() {
            return new ExamAttempt(id, examId, studentId, score, startedAt, completedAt, status, terminationReason, createdAt);
        }
    }

    public LocalDateTime getDeadlineAt() { return deadlineAt; }
    public void setDeadlineAt(LocalDateTime deadlineAt) { this.deadlineAt = deadlineAt; }

    public Long getRemainingSeconds() {
        if (deadlineAt == null || !"in_progress".equals(status)) return null;
        return Math.max(0, java.time.Duration.between(LocalDateTime.now(), deadlineAt).toSeconds());
    }

    @JsonIgnore
    public String getReviewJson() { return reviewJson; }
    public void setReviewJson(String reviewJson) { this.reviewJson = reviewJson; }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getExamId() { return examId; }
    public void setExamId(Long examId) { this.examId = examId; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Integer getScore() { return score; }
    public void setScore(Integer score) { this.score = score; }

    public LocalDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(LocalDateTime startedAt) { this.startedAt = startedAt; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getTerminationReason() { return terminationReason; }
    public void setTerminationReason(String terminationReason) { this.terminationReason = terminationReason; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
