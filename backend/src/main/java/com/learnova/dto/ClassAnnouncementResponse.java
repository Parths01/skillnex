package com.learnova.dto;

import java.time.Instant;
import java.time.LocalDate;

/** A scoped notice; never include author account identifiers or request idempotency keys. */
public record ClassAnnouncementResponse(
        Long id, Long classId, String className, String title, String body,
        LocalDate dueDate, String deadlineStatus, Long daysUntilDue,
        Instant publishedAt, Instant withdrawnAt, boolean canWithdraw) {}
