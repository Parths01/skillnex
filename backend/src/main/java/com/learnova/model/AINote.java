package com.learnova.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "ai_notes")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AINote {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "topic_id")
    private Long topicId;

    @Column(name = "generated_by")
    private Long generatedBy;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "grade_level")
    private String gradeLevel;

    @Column(name = "note_type")
    private String noteType; // summary, explanation, key_points, examples

    @Builder.Default
    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}
