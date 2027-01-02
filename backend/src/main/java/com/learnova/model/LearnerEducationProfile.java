package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "learner_education_profiles")
public class LearnerEducationProfile {
    public enum EducationLevel { SCHOOL, JUNIOR_COLLEGE, UNDERGRADUATE, POSTGRADUATE, OTHER }

    @Id
    @Column(name = "student_id")
    private Long studentId;
    @Enumerated(EnumType.STRING)
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.VARCHAR)
    @Column(name = "education_level", nullable = false, length = 32)
    private EducationLevel educationLevel;
    private Integer grade;
    @Column(name = "course_name", length = 120)
    private String courseName;
    @Column(name = "study_year")
    private Integer studyYear;
    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected LearnerEducationProfile() {}

    public LearnerEducationProfile(Long studentId, EducationLevel educationLevel, Integer grade, String courseName, Integer studyYear) {
        this.studentId = studentId;
        this.educationLevel = educationLevel;
        this.grade = grade;
        this.courseName = courseName;
        this.studyYear = studyYear;
        this.updatedAt = LocalDateTime.now();
    }
    public Long getStudentId() { return studentId; }
    public EducationLevel getEducationLevel() { return educationLevel; }
    public Integer getGrade() { return grade; }
    public String getCourseName() { return courseName; }
    public Integer getStudyYear() { return studyYear; }
}
