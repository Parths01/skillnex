package com.learnova.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "doubts")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Doubt {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "student_id")
    private UUID studentId;

    @Column(name = "subject_id")
    private UUID subjectId;

    @Column(nullable = false)
    private String question;

    @Column(name = "image_url")
    private String imageUrl;

    @Column(name = "ai_answer", columnDefinition = "TEXT")
    private String aiAnswer;

    @Column(name = "teacher_answer", columnDefinition = "TEXT")
    private String teacherAnswer;

    private String status = "open"; // open, answered

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();
}
