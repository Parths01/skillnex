package com.learnova.dto;

import jakarta.validation.constraints.*;
import java.time.Instant;

public final class AssignmentDtos {
    private AssignmentDtos() {}

    public record CreateRequest(@NotNull @Positive Long classId, @NotNull @Positive Long subjectId,
                                @NotBlank @Size(max=160) String title, @NotBlank @Size(max=8000) String instructions,
                                @NotNull Instant dueAt, @NotNull @Min(1) @Max(1000) Integer maxMarks) {}
    public record EditRequest(@NotBlank @Size(max=160) String title, @NotBlank @Size(max=8000) String instructions,
                              @NotNull Instant dueAt, @NotNull @Min(1) @Max(1000) Integer maxMarks) {}
    public record SubmitRequest(@NotBlank @Size(max=12000) String text) {}
    public record GradeRequest(@NotNull @Min(0) @Max(1000) Integer score, @Size(max=2000) String feedback) {}

    public record SliceView<T>(java.util.List<T> items, int page, int size, boolean hasMore) {}

    public record SubmissionView(Long id, Long studentId, String studentName, String text, Instant submittedAt,
                                 Integer score, String feedback, Instant gradedAt) {}
    public record AssignmentView(Long id, Long classId, String className, Long subjectId, String subjectName,
                                 String title, String instructions, Instant dueAt, int maxMarks, String status,
                                 Instant createdAt, Instant publishedAt, Long submissionCount,
                                 SubmissionView ownSubmission) {}
}
