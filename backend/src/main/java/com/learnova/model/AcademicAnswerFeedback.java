package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "academic_answer_feedback", uniqueConstraints = @UniqueConstraint(columnNames = {"cache_entry_id", "voter_hash"}))
public class AcademicAnswerFeedback {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "cache_entry_id", nullable = false)
    @org.hibernate.annotations.OnDelete(action = org.hibernate.annotations.OnDeleteAction.CASCADE)
    private AcademicResponseCacheEntry cacheEntry;
    // Per-answer HMAC pseudonym; no account ID, question, profile, or raw feedback.
    @Column(name = "voter_hash", nullable = false, length = 64)
    private String voterHash;
    @Column(nullable = false)
    private boolean helpful;
    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected AcademicAnswerFeedback() {}

    public AcademicAnswerFeedback(AcademicResponseCacheEntry cacheEntry, String voterHash, boolean helpful, LocalDateTime createdAt) {
        this.cacheEntry = cacheEntry;
        this.voterHash = voterHash;
        this.helpful = helpful;
        this.createdAt = createdAt;
    }

    public boolean isHelpful() { return helpful; }
}
