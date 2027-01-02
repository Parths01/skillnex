package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Entity
@Table(name = "assignments")
public class Assignment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "teacher_id", nullable = false)
    private Long teacherId;
    @Column(name = "class_id", nullable = false)
    private Long classId;
    @Column(name = "subject_id", nullable = false)
    private Long subjectId;
    @Column(nullable = false, length = 160)
    private String title;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String instructions;
    @Column(name = "due_at", nullable = false)
    private LocalDateTime dueAt;
    @Column(name = "max_marks", nullable = false)
    private int maxMarks;
    @Column(nullable = false, length = 16)
    private String status = "DRAFT";
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    protected Assignment() {}

    public Assignment(Long teacherId, Long classId, Long subjectId, String title, String instructions,
                      LocalDateTime dueAt, int maxMarks) {
        this.teacherId = teacherId;
        this.classId = classId;
        this.subjectId = subjectId;
        this.createdAt = LocalDateTime.now(ZoneOffset.UTC);
        edit(title, instructions, dueAt, maxMarks);
    }
    public void edit(String title, String instructions, LocalDateTime dueAt, int maxMarks) {
        this.title = title;
        this.instructions = instructions;
        this.dueAt = dueAt;
        this.maxMarks = maxMarks;
    }
    public void publish(LocalDateTime now) {
        status = "PUBLISHED";
        publishedAt = now;
    }
    public Long getId() { return id; }
    public Long getTeacherId() { return teacherId; }
    public Long getClassId() { return classId; }
    public Long getSubjectId() { return subjectId; }
    public String getTitle() { return title; }
    public String getInstructions() { return instructions; }
    public LocalDateTime getDueAt() { return dueAt; }
    public int getMaxMarks() { return maxMarks; }
    public String getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
}
