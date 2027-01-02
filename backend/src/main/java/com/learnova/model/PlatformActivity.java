package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Request metadata only. Never stores user identity, request content, URLs or credentials. */
@Entity
@Table(name = "platform_activity")
public class PlatformActivity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 48)
    private String category;
    @Column(nullable = false, length = 8)
    private String requestMethod;
    @Column(nullable = false, length = 24)
    private String actorRole;
    @Column(nullable = false)
    private int httpStatus;
    @Column(nullable = false)
    private long durationMs;
    @Column(nullable = false)
    private LocalDateTime createdAt;
}
