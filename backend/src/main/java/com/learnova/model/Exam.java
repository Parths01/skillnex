package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "exams")
public class Exam {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "subject_id")
    private Long subjectId;

    @Column(nullable = false)
    private String title;

    @Column(length = 4000)
    private String description;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Column(name = "total_marks")
    private Integer totalMarks;

    @Column(name = "scheduled_at")
    private LocalDateTime scheduledAt;

    @Column(name = "is_proctored")
    private Boolean isProctored = false;

    @Column(name = "created_by")
    private Long createdBy;

    private String status = "draft"; // draft, scheduled, active, completed

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public Exam() {}

    public Exam(Long id, Long subjectId, String title, String description, Integer durationMinutes, Integer totalMarks, LocalDateTime scheduledAt, Boolean isProctored, Long createdBy, String status, LocalDateTime createdAt) {
        this.id = id;
        this.subjectId = subjectId;
        this.title = title;
        this.description = description;
        this.durationMinutes = durationMinutes;
        this.totalMarks = totalMarks;
        this.scheduledAt = scheduledAt;
        this.isProctored = isProctored != null ? isProctored : false;
        this.createdBy = createdBy;
        this.status = status != null ? status : "draft";
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public static ExamBuilder builder() {
        return new ExamBuilder();
    }

    public static class ExamBuilder {
        private Long id;
        private Long subjectId;
        private String title;
        private String description;
        private Integer durationMinutes;
        private Integer totalMarks;
        private LocalDateTime scheduledAt;
        private Boolean isProctored = false;
        private Long createdBy;
        private String status = "draft";
        private LocalDateTime createdAt = LocalDateTime.now();

        public ExamBuilder id(Long id) { this.id = id; return this; }
        public ExamBuilder subjectId(Long subjectId) { this.subjectId = subjectId; return this; }
        public ExamBuilder title(String title) { this.title = title; return this; }
        public ExamBuilder description(String description) { this.description = description; return this; }
        public ExamBuilder durationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; return this; }
        public ExamBuilder totalMarks(Integer totalMarks) { this.totalMarks = totalMarks; return this; }
        public ExamBuilder scheduledAt(LocalDateTime scheduledAt) { this.scheduledAt = scheduledAt; return this; }
        public ExamBuilder isProctored(Boolean isProctored) { this.isProctored = isProctored; return this; }
        public ExamBuilder createdBy(Long createdBy) { this.createdBy = createdBy; return this; }
        public ExamBuilder status(String status) { this.status = status; return this; }
        public ExamBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public Exam build() {
            return new Exam(id, subjectId, title, description, durationMinutes, totalMarks, scheduledAt, isProctored, createdBy, status, createdAt);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }

    public Integer getTotalMarks() { return totalMarks; }
    public void setTotalMarks(Integer totalMarks) { this.totalMarks = totalMarks; }

    public LocalDateTime getScheduledAt() { return scheduledAt; }
    public void setScheduledAt(LocalDateTime scheduledAt) { this.scheduledAt = scheduledAt; }

    public Boolean getIsProctored() { return isProctored; }
    public void setIsProctored(Boolean isProctored) { this.isProctored = isProctored; }

    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
