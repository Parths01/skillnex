package com.learnova.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateClassRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 30) String gradeLevel,
        @Size(max = 30) String academicYear) {
}
