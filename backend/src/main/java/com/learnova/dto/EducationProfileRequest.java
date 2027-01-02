package com.learnova.dto;

import com.learnova.model.LearnerEducationProfile.EducationLevel;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record EducationProfileRequest(
        @NotNull EducationLevel educationLevel,
        Integer grade,
        @Size(max = 120) String courseName,
        Integer studyYear) {}
