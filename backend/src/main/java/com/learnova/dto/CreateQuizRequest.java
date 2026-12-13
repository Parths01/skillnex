package com.learnova.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateQuizRequest(
        @NotNull @Positive Long topicId,
        @NotBlank @Size(max = 255) String title,
        @Min(1) Integer durationMinutes,
        @Min(0) Integer totalMarks,
        Boolean isActive) {
}
