package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "topic_completions", uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "topic_id"}))
public class TopicCompletion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "student_id", nullable = false)
    private Long studentId;
    @Column(name = "topic_id", nullable = false)
    private Long topicId;
    @Column(name = "completed_at", nullable = false)
    private LocalDateTime completedAt;

    protected TopicCompletion() {}

    public TopicCompletion(Long studentId, Long topicId, LocalDateTime completedAt) {
        this.studentId = studentId;
        this.topicId = topicId;
        this.completedAt = completedAt;
    }

    public Long getId() { return id; }
    public Long getStudentId() { return studentId; }
    public Long getTopicId() { return topicId; }
    public LocalDateTime getCompletedAt() { return completedAt; }
}
