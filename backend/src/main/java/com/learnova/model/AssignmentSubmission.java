package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "assignment_submissions", uniqueConstraints = @UniqueConstraint(columnNames = {"assignment_id", "student_id"}))
public class AssignmentSubmission {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "assignment_id", nullable = false)
    private Long assignmentId;
    @Column(name = "student_id", nullable = false)
    private Long studentId;
    @Column(name = "submission_text", nullable = false, columnDefinition = "TEXT")
    private String text;
    @Column(name = "submitted_at", nullable = false)
    private LocalDateTime submittedAt;
    private Integer score;
    @Column(columnDefinition = "TEXT")
    private String feedback;
    @Column(name = "graded_at")
    private LocalDateTime gradedAt;

    protected AssignmentSubmission() {}
    public AssignmentSubmission(Long assignmentId, Long studentId, String text, LocalDateTime submittedAt) {
        this.assignmentId = assignmentId;
        this.studentId = studentId;
        this.text = text;
        this.submittedAt = submittedAt;
    }
    public void grade(int score, String feedback, LocalDateTime now) {
        this.score = score;
        this.feedback = feedback;
        this.gradedAt = now;
    }
    public Long getId() { return id; }
    public Long getAssignmentId() { return assignmentId; }
    public Long getStudentId() { return studentId; }
    public String getText() { return text; }
    public LocalDateTime getSubmittedAt() { return submittedAt; }
    public Integer getScore() { return score; }
    public String getFeedback() { return feedback; }
    public LocalDateTime getGradedAt() { return gradedAt; }
}
