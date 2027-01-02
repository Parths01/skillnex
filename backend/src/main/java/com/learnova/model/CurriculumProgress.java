package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "curriculum_progress", uniqueConstraints = @UniqueConstraint(columnNames = {"student_id", "chapter_id"}))
public class CurriculumProgress {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;
    @Column(name = "chapter_id", nullable = false, length = 180)
    private String chapterId;
    @Column(nullable = false)
    private boolean completed;
    @Column(nullable = false)
    private int attempts;
    @Column(name = "correct_answers", nullable = false)
    private int correctAnswers;
    @Column(name = "total_questions", nullable = false)
    private int totalQuestions;
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected CurriculumProgress() {}

    public CurriculumProgress(Long studentId, String chapterId) {
        this.studentId = studentId;
        this.chapterId = chapterId;
        this.updatedAt = LocalDateTime.now(ZoneOffset.UTC);
    }

    public Long getId() { return id; }
    public Long getStudentId() { return studentId; }
    public String getChapterId() { return chapterId; }
    public boolean isCompleted() { return completed; }
    public int getAttempts() { return attempts; }
    public int getCorrectAnswers() { return correctAnswers; }
    public int getTotalQuestions() { return totalQuestions; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setCompleted(boolean completed) {
        if (this.completed != completed) {
            this.completed = completed;
            this.updatedAt = LocalDateTime.now(ZoneOffset.UTC);
        }
    }

    /** Aggregated self-assessment only, not exam scores or verified academic competency. */
    public void recordPractice(int correct, int total) {
        attempts++;
        correctAnswers += correct;
        totalQuestions += total;
        updatedAt = LocalDateTime.now(ZoneOffset.UTC);
    }
}
