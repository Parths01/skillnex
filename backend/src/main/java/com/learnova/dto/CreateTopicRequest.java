package com.learnova.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateTopicRequest(
        @NotBlank @Size(max = 255) String title,
        @Size(max = 4000) String description,
        @Min(0) Integer orderIndex) {
}
