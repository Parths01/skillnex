package com.learnova.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AnswerDoubtRequest(@NotBlank @Size(max = 4000) String teacherAnswer) {
}
