package com.learnova.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AcademicAnswerFeedbackRequest(
        @NotBlank @Size(max = 160) String receipt,
        @NotNull Boolean helpful
) {}
