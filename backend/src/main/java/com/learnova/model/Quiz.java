package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "quizzes")
public class Quiz {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "topic_id")
    private Long topicId;

    @Column(nullable = false)
    private String title;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Column(name = "total_marks")
    private Integer totalMarks;

    @Column(name = "created_by")
    private Long createdBy;

    @Column(name = "is_active")
    private Boolean isActive = true;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public Quiz() {}

    public Quiz(Long id, Long topicId, String title, Integer durationMinutes, Integer totalMarks, Long createdBy, Boolean isActive, LocalDateTime createdAt) {
        this.id = id;
        this.topicId = topicId;
        this.title = title;
        this.durationMinutes = durationMinutes;
        this.totalMarks = totalMarks;
        this.createdBy = createdBy;
        this.isActive = isActive != null ? isActive : true;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public static QuizBuilder builder() {
        return new QuizBuilder();
    }

    public static class QuizBuilder {
        private Long id;
        private Long topicId;
        private String title;
        private Integer durationMinutes;
        private Integer totalMarks;
        private Long createdBy;
        private Boolean isActive = true;
        private LocalDateTime createdAt = LocalDateTime.now();

        public QuizBuilder id(Long id) { this.id = id; return this; }
        public QuizBuilder topicId(Long topicId) { this.topicId = topicId; return this; }
        public QuizBuilder title(String title) { this.title = title; return this; }
        public QuizBuilder durationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; return this; }
        public QuizBuilder totalMarks(Integer totalMarks) { this.totalMarks = totalMarks; return this; }
        public QuizBuilder createdBy(Long createdBy) { this.createdBy = createdBy; return this; }
        public QuizBuilder isActive(Boolean isActive) { this.isActive = isActive; return this; }
        public QuizBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public Quiz build() {
            return new Quiz(id, topicId, title, durationMinutes, totalMarks, createdBy, isActive, createdAt);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTopicId() { return topicId; }
    public void setTopicId(Long topicId) { this.topicId = topicId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }

    public Integer getTotalMarks() { return totalMarks; }
    public void setTotalMarks(Integer totalMarks) { this.totalMarks = totalMarks; }

    public Long getCreatedBy() { return createdBy; }
    public void setCreatedBy(Long createdBy) { this.createdBy = createdBy; }

    public Boolean getIsActive() { return isActive; }
    public void setIsActive(Boolean isActive) { this.isActive = isActive; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
