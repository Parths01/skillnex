package com.learnova.dto;

import java.util.List;

public record CurriculumRecommendationResponse(Integer grade, String stage, String course, String subject,
                                                String message, List<Item> recommendations) {
    public record Item(String chapterId, Integer grade, String stage, List<String> courses, String subject,
                       String title, Kind kind, String reason, Integer scorePercent, int attemptCount) {}
    public enum Kind { WEAK, CONTINUE, NEXT, REVISE }
}
