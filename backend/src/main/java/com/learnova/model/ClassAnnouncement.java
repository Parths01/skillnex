package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "class_announcements", uniqueConstraints = @UniqueConstraint(
        name = "uq_class_announcement_request", columnNames = {"author_id", "request_key"}))
public class ClassAnnouncement {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "class_id", nullable = false)
    private Long classId;
    @Column(name = "author_id", nullable = false)
    private Long authorId;
    @Column(name = "request_key", nullable = false, length = 36)
    private String requestKey;
    @Column(nullable = false, length = 120)
    private String title;
    @Column(nullable = false, length = 2000)
    private String body;
    @Column(name = "due_date")
    private LocalDate dueDate;
    @Column(name = "published_at", nullable = false)
    private LocalDateTime publishedAt;
    @Column(name = "withdrawn_at")
    private LocalDateTime withdrawnAt;

    protected ClassAnnouncement() {}

    public ClassAnnouncement(Long classId, Long authorId, String requestKey, String title,
                             String body, LocalDate dueDate, LocalDateTime publishedAt) {
        this.classId = classId;
        this.authorId = authorId;
        this.requestKey = requestKey;
        this.title = title;
        this.body = body;
        this.dueDate = dueDate;
        this.publishedAt = publishedAt;
    }

    public Long getId() { return id; }
    public Long getClassId() { return classId; }
    public Long getAuthorId() { return authorId; }
    public String getRequestKey() { return requestKey; }
    public String getTitle() { return title; }
    public String getBody() { return body; }
    public LocalDate getDueDate() { return dueDate; }
    public LocalDateTime getPublishedAt() { return publishedAt; }
    public LocalDateTime getWithdrawnAt() { return withdrawnAt; }
    public void withdraw(LocalDateTime now) { if (withdrawnAt == null) withdrawnAt = now; }
}
