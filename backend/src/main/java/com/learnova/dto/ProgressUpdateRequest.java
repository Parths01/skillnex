package com.learnova.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record ProgressUpdateRequest(
        @NotNull @Positive Long studentId,
        @NotNull @Positive Long subjectId,
        @NotNull @Min(0) Integer topicsCompleted) {
}
