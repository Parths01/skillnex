package com.learnova.dto;

import com.learnova.model.CurriculumProgress;
import java.time.Instant;
import java.time.ZoneOffset;

public record CurriculumProgressResponse(
        String chapterId, boolean completed, int attempts, int correctAnswers, int totalQuestions,
        Instant updatedAt, String assessmentMode) {
    public static CurriculumProgressResponse from(CurriculumProgress progress) {
        return new CurriculumProgressResponse(progress.getChapterId(), progress.isCompleted(), progress.getAttempts(),
                progress.getCorrectAnswers(), progress.getTotalQuestions(),
                progress.getUpdatedAt().toInstant(ZoneOffset.UTC), "self_assessed");
    }
}
