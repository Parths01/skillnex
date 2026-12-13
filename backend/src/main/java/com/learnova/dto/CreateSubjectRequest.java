package com.learnova.dto;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSubjectRequest(
        @NotBlank @Size(max = 160) String name,
        @Size(max = 2000) String description,
        @Positive Long classId,
        @Positive Long teacherId,
        @Size(max = 2048) String thumbnailUrl) {
}
