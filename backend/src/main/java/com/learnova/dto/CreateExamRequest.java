package com.learnova.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.Valid;
import java.util.List;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record CreateExamRequest(
        @Positive Long subjectId,
        @NotBlank @Size(max = 255) String title,
        @Size(max = 4000) String description,
        @Min(1) @Max(300) Integer durationMinutes,
        @Min(0) @Max(100000) Integer totalMarks,
        LocalDateTime scheduledAt,
        Boolean isProctored,
        @Size(max = 100) List<@Valid CreateQuestionRequest> questions,
        Boolean publish) {
}
