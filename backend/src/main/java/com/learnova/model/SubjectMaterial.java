package com.learnova.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "subject_materials")
public class SubjectMaterial {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "subject_id", nullable = false)
    private Long subjectId;

    @Column(name = "topic_id")
    private Long topicId;

    @Column(nullable = false)
    private String title;

    @Column(name = "file_name", nullable = false)
    private String fileName;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String extractedText;

    @Column(name = "uploaded_by", nullable = false)
    private Long uploadedBy;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected SubjectMaterial() {}

    public SubjectMaterial(Long subjectId, Long topicId, String title, String fileName, String extractedText, Long uploadedBy) {
        this.subjectId = subjectId;
        this.topicId = topicId;
        this.title = title;
        this.fileName = fileName;
        this.extractedText = extractedText;
        this.uploadedBy = uploadedBy;
    }

    public static final String TEXT_NOTE_FILENAME = "Teacher note";
    public boolean isTextNote() { return TEXT_NOTE_FILENAME.equals(fileName); }
    public void update(String title, Long topicId, String text) {
        this.title = title;
        this.topicId = topicId;
        if (text != null) this.extractedText = text;
    }

    public Long getId() { return id; }
    public Long getSubjectId() { return subjectId; }
    public Long getTopicId() { return topicId; }
    public String getTitle() { return title; }
    public String getFileName() { return fileName; }
    public String getExtractedText() { return extractedText; }
    public Long getUploadedBy() { return uploadedBy; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
