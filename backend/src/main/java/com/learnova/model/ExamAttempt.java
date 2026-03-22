package com.learnova.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "exam_attempts")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExamAttempt {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "exam_id")
    private UUID examId;

    @Column(name = "student_id")
    private UUID studentId;

    private Integer score;

    @Column(name = "started_at")
    private LocalDateTime startedAt = LocalDateTime.now();

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    private String status = "in_progress"; // in_progress, completed, terminated

    @Column(name = "termination_reason")
    private String terminationReason;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}
