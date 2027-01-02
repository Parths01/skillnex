package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "subjects")
public class Subject {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(length = 2000)
    private String description;

    @Column(name = "class_id")
    private Long classId;

    @Column(name = "teacher_id")
    private Long teacherId;

    @Column(name = "thumbnail_url", length = 2048)
    private String thumbnailUrl;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public Subject() {}

    public Subject(Long id, String name, String description, Long classId, Long teacherId, String thumbnailUrl, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.classId = classId;
        this.teacherId = teacherId;
        this.thumbnailUrl = thumbnailUrl;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public static SubjectBuilder builder() {
        return new SubjectBuilder();
    }

    public static class SubjectBuilder {
        private Long id;
        private String name;
        private String description;
        private Long classId;
        private Long teacherId;
        private String thumbnailUrl;
        private LocalDateTime createdAt = LocalDateTime.now();

        public SubjectBuilder id(Long id) { this.id = id; return this; }
        public SubjectBuilder name(String name) { this.name = name; return this; }
        public SubjectBuilder description(String description) { this.description = description; return this; }
        public SubjectBuilder classId(Long classId) { this.classId = classId; return this; }
        public SubjectBuilder teacherId(Long teacherId) { this.teacherId = teacherId; return this; }
        public SubjectBuilder thumbnailUrl(String thumbnailUrl) { this.thumbnailUrl = thumbnailUrl; return this; }
        public SubjectBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public Subject build() {
            return new Subject(id, name, description, classId, teacherId, thumbnailUrl, createdAt);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }

    public Long getTeacherId() { return teacherId; }
    public void setTeacherId(Long teacherId) { this.teacherId = teacherId; }

    public String getThumbnailUrl() { return thumbnailUrl; }
    public void setThumbnailUrl(String thumbnailUrl) { this.thumbnailUrl = thumbnailUrl; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
