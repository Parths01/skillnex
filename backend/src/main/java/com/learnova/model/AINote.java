package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "ai_notes")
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
    private String noteType;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public AINote() {}

    public AINote(Long id, Long topicId, Long generatedBy, String content, String gradeLevel, String noteType, LocalDateTime createdAt) {
        this.id = id;
        this.topicId = topicId;
        this.generatedBy = generatedBy;
        this.content = content;
        this.gradeLevel = gradeLevel;
        this.noteType = noteType;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public static AINoteBuilder builder() {
        return new AINoteBuilder();
    }

    public static class AINoteBuilder {
        private Long id;
        private Long topicId;
        private Long generatedBy;
        private String content;
        private String gradeLevel;
        private String noteType;
        private LocalDateTime createdAt = LocalDateTime.now();

        public AINoteBuilder id(Long id) { this.id = id; return this; }
        public AINoteBuilder topicId(Long topicId) { this.topicId = topicId; return this; }
        public AINoteBuilder generatedBy(Long generatedBy) { this.generatedBy = generatedBy; return this; }
        public AINoteBuilder content(String content) { this.content = content; return this; }
        public AINoteBuilder gradeLevel(String gradeLevel) { this.gradeLevel = gradeLevel; return this; }
        public AINoteBuilder noteType(String noteType) { this.noteType = noteType; return this; }
        public AINoteBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public AINote build() {
            return new AINote(id, topicId, generatedBy, content, gradeLevel, noteType, createdAt);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getTopicId() { return topicId; }
    public void setTopicId(Long topicId) { this.topicId = topicId; }

    public Long getGeneratedBy() { return generatedBy; }
    public void setGeneratedBy(Long generatedBy) { this.generatedBy = generatedBy; }

    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }

    public String getGradeLevel() { return gradeLevel; }
    public void setGradeLevel(String gradeLevel) { this.gradeLevel = gradeLevel; }

    public String getNoteType() { return noteType; }
    public void setNoteType(String noteType) { this.noteType = noteType; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
