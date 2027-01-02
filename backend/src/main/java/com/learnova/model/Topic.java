package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "topics")
public class Topic {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "subject_id")
    private Long subjectId;

    @Column(nullable = false)
    private String title;

    @Column(length = 4000)
    private String description;

    @Column(name = "order_index")
    private Integer orderIndex = 0;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public Topic() {}

    public Topic(Long id, Long subjectId, String title, String description, Integer orderIndex, LocalDateTime createdAt) {
        this.id = id;
        this.subjectId = subjectId;
        this.title = title;
        this.description = description;
        this.orderIndex = orderIndex != null ? orderIndex : 0;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public static TopicBuilder builder() {
        return new TopicBuilder();
    }

    public static class TopicBuilder {
        private Long id;
        private Long subjectId;
        private String title;
        private String description;
        private Integer orderIndex = 0;
        private LocalDateTime createdAt = LocalDateTime.now();

        public TopicBuilder id(Long id) { this.id = id; return this; }
        public TopicBuilder subjectId(Long subjectId) { this.subjectId = subjectId; return this; }
        public TopicBuilder title(String title) { this.title = title; return this; }
        public TopicBuilder description(String description) { this.description = description; return this; }
        public TopicBuilder orderIndex(Integer orderIndex) { this.orderIndex = orderIndex; return this; }
        public TopicBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public Topic build() {
            return new Topic(id, subjectId, title, description, orderIndex, createdAt);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getOrderIndex() { return orderIndex; }
    public void setOrderIndex(Integer orderIndex) { this.orderIndex = orderIndex; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
