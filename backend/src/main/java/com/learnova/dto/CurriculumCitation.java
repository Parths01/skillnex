package com.learnova.dto;

import java.util.List;

public record CurriculumCitation(String id, Integer grade, String subject, String title, String stage, List<String> courses) {
    public CurriculumCitation(String id, Integer grade, String subject, String title) {
        this(id, grade, subject, title, grade == null ? null : grade <= 10 ? "SCHOOL" : "JUNIOR_COLLEGE", List.of());
    }
}
