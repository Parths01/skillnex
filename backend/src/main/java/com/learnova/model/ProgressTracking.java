package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "progress_tracking", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"student_id", "subject_id"})
})
public class ProgressTracking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "subject_id", nullable = false)
    private Long subjectId;

    @Column(name = "topics_completed")
    private Integer topicsCompleted = 0;

    @Column(name = "total_topics")
    private Integer totalTopics = 0;

    @Column(name = "completion_percentage")
    private Double completionPercentage = 0.0;

    @Column(name = "last_studied_at")
    private LocalDateTime lastStudiedAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();

    public ProgressTracking() {}

    public ProgressTracking(Long id, Long studentId, Long subjectId, Integer topicsCompleted, Integer totalTopics, Double completionPercentage, LocalDateTime lastStudiedAt, LocalDateTime updatedAt) {
        this.id = id;
        this.studentId = studentId;
        this.subjectId = subjectId;
        this.topicsCompleted = topicsCompleted != null ? topicsCompleted : 0;
        this.totalTopics = totalTopics != null ? totalTopics : 0;
        this.completionPercentage = completionPercentage != null ? completionPercentage : 0.0;
        this.lastStudiedAt = lastStudiedAt;
        this.updatedAt = updatedAt != null ? updatedAt : LocalDateTime.now();
    }

    public static ProgressTrackingBuilder builder() {
        return new ProgressTrackingBuilder();
    }

    public static class ProgressTrackingBuilder {
        private Long id;
        private Long studentId;
        private Long subjectId;
        private Integer topicsCompleted = 0;
        private Integer totalTopics = 0;
        private Double completionPercentage = 0.0;
        private LocalDateTime lastStudiedAt;
        private LocalDateTime updatedAt = LocalDateTime.now();

        public ProgressTrackingBuilder id(Long id) { this.id = id; return this; }
        public ProgressTrackingBuilder studentId(Long studentId) { this.studentId = studentId; return this; }
        public ProgressTrackingBuilder subjectId(Long subjectId) { this.subjectId = subjectId; return this; }
        public ProgressTrackingBuilder topicsCompleted(Integer topicsCompleted) { this.topicsCompleted = topicsCompleted; return this; }
        public ProgressTrackingBuilder totalTopics(Integer totalTopics) { this.totalTopics = totalTopics; return this; }
        public ProgressTrackingBuilder completionPercentage(Double completionPercentage) { this.completionPercentage = completionPercentage; return this; }
        public ProgressTrackingBuilder lastStudiedAt(LocalDateTime lastStudiedAt) { this.lastStudiedAt = lastStudiedAt; return this; }
        public ProgressTrackingBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }

        public ProgressTracking build() {
            return new ProgressTracking(id, studentId, subjectId, topicsCompleted, totalTopics, completionPercentage, lastStudiedAt, updatedAt);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }

    public Integer getTopicsCompleted() { return topicsCompleted; }
    public void setTopicsCompleted(Integer topicsCompleted) { this.topicsCompleted = topicsCompleted; }

    public Integer getTotalTopics() { return totalTopics; }
    public void setTotalTopics(Integer totalTopics) { this.totalTopics = totalTopics; }

    public Double getCompletionPercentage() { return completionPercentage; }
    public void setCompletionPercentage(Double completionPercentage) { this.completionPercentage = completionPercentage; }

    public LocalDateTime getLastStudiedAt() { return lastStudiedAt; }
    public void setLastStudiedAt(LocalDateTime lastStudiedAt) { this.lastStudiedAt = lastStudiedAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
