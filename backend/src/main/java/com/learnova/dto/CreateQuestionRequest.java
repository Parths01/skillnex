package com.learnova.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record CreateQuestionRequest(
        @Positive Long quizId,
        @Positive Long examId,
        @Positive Long subjectId,
        @NotBlank @Size(max = 4000) String questionText,
        @NotBlank @Size(max = 1000) String optionA,
        @NotBlank @Size(max = 1000) String optionB,
        @Size(max = 1000) String optionC,
        @Size(max = 1000) String optionD,
        @NotBlank @jakarta.validation.constraints.Pattern(regexp = "[A-Da-d]") String correctOption,
        @Min(1) @Max(1000) Integer marks,
        @Positive Long practiceTopicId,
        @jakarta.validation.constraints.Pattern(regexp = "easy|medium|hard") String practiceDifficulty) {
}
