package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "academic_response_cache", uniqueConstraints = @UniqueConstraint(columnNames = {"scope_hash","question_hash"}))
public class AcademicResponseCacheEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "scope_hash", nullable = false, length = 64)
    private String scopeHash;
    @Column(name = "question_hash", nullable = false, length = 64)
    private String questionHash;
    @Column(name = "semantic_hash", nullable = false, length = 64)
    private String semanticHash;
    @Column(name = "answer_text", nullable = false, columnDefinition = "TEXT")
    private String answerText;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;
    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "review_required_at")
    private LocalDateTime reviewRequiredAt;

    protected AcademicResponseCacheEntry() {}

    public AcademicResponseCacheEntry(String scopeHash, String questionHash, String semanticHash,
                                      String answerText, LocalDateTime createdAt, LocalDateTime expiresAt) {
        this.scopeHash = scopeHash;
        this.questionHash = questionHash;
        this.semanticHash = semanticHash;
        this.answerText = answerText;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }
    public Long getId() { return id; }
    public String getScopeHash() { return scopeHash; }
    public String getQuestionHash() { return questionHash; }
    public String getSemanticHash() { return semanticHash; }
    public String getAnswerText() { return answerText; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getExpiresAt() { return expiresAt; }
    public boolean requiresReview() { return reviewRequiredAt != null; }
    public void markForReview(LocalDateTime now) {
        if (reviewRequiredAt == null) reviewRequiredAt = now;
    }
}
