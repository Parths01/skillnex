package com.learnova.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record EnrollStudentRequest(
        @NotNull @Positive Long studentId,
        @NotNull @Positive Long classId) {
}
