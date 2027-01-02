package com.learnova.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.Valid;
import java.util.List;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateQuizRequest(
        @NotNull @Positive Long topicId,
        @NotBlank @Size(max = 255) String title,
        @Min(1) @Max(300) Integer durationMinutes,
        @Min(0) @Max(100000) Integer totalMarks,
        Boolean isActive,
        @Size(max = 100) List<@Valid CreateQuestionRequest> questions) {
}
