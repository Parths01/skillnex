package com.learnova.dto;

import jakarta.validation.constraints.*;
import java.time.LocalDate;

public record TeachingPlanRequest(
        @NotNull @Positive Long classId,
        @Positive Long topicId,
        @NotNull LocalDate plannedDate,
        @NotBlank @Size(max = 180) String title,
        @Size(max = 4000) String notes,
        @NotNull @Pattern(regexp = "planned|completed|cancelled") String status) {}
