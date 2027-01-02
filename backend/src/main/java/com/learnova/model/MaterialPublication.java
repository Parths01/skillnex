package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "material_publications")
public class MaterialPublication {
    @Id
    @Column(name = "material_id")
    private Long materialId;
    @Column(name = "subject_id", nullable = false)
    private Long subjectId;
    @Column(name = "class_id", nullable = false)
    private Long classId;
    @Column(name = "teacher_id", nullable = false)
    private Long teacherId;
    @Column(nullable = false)
    private String title;
    @Column(nullable = false, columnDefinition = "TEXT")
    private String content;
    @Column(nullable = false, length = 16)
    private String format;
    @Column(name = "review_digest", nullable = false, length = 64)
    private String reviewDigest;
    @Column(name = "published_at", nullable = false)
    private LocalDateTime publishedAt;
    protected MaterialPublication() {}

    public MaterialPublication(Long materialId, Long subjectId, Long classId, Long teacherId, String title,
                               String content, String format, String reviewDigest, LocalDateTime publishedAt) {
        this.materialId = materialId;
        replace(subjectId, classId, teacherId, title, content, format, reviewDigest, publishedAt);
    }
    public void replace(Long subjectId, Long classId, Long teacherId, String title, String content,
                        String format, String reviewDigest, LocalDateTime publishedAt) {
        this.subjectId = subjectId;
        this.classId = classId;
        this.teacherId = teacherId;
        this.title = title;
        this.content = content;
        this.format = format;
        this.reviewDigest = reviewDigest;
        this.publishedAt = publishedAt;
    }

    public Long getMaterialId() { return materialId; }
    public Long getSubjectId() { return subjectId; }
    public Long getClassId() { return classId; }
    public Long getTeacherId() { return teacherId; }
    public String getTitle() { return title; }
    public String getContent() { return content; }
    public String getFormat() { return format; }
    public String getReviewDigest() { return reviewDigest; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
}
