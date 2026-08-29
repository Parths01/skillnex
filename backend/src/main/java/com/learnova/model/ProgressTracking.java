package com.learnova.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "progress_tracking", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"student_id", "subject_id"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProgressTracking {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "subject_id", nullable = false)
    private Long subjectId;

    @Builder.Default
    @Column(name = "topics_completed")
    private Integer topicsCompleted = 0;

    @Builder.Default
    @Column(name = "total_topics")
    private Integer totalTopics = 0;

    @Builder.Default
    @Column(name = "completion_percentage")
    private Double completionPercentage = 0.0;

    @Column(name = "last_studied_at")
    private LocalDateTime lastStudiedAt;

    @Builder.Default
    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();
}
