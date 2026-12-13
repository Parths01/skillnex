package com.learnova.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CompleteTopicRequest(@NotNull @Positive Long subjectId) {
}
