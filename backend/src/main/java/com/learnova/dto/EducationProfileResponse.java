package com.learnova.dto;

import com.learnova.model.LearnerEducationProfile;
import com.learnova.model.LearnerEducationProfile.EducationLevel;

public record EducationProfileResponse(EducationLevel educationLevel, Integer grade, String courseName, Integer studyYear) {
    public static EducationProfileResponse empty() { return new EducationProfileResponse(null, null, null, null); }
    public static EducationProfileResponse from(LearnerEducationProfile profile) {
        return new EducationProfileResponse(profile.getEducationLevel(), profile.getGrade(), profile.getCourseName(), profile.getStudyYear());
    }
}
