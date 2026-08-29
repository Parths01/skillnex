package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "classes")
public class ClassEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "school_id", nullable = false)
    private Long schoolId;

    @Column(nullable = false)
    private String name;

    @Column(name = "grade_level")
    private String gradeLevel;

    @Column(name = "academic_year")
    private String academicYear;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public ClassEntity() {}

    public ClassEntity(Long id, Long schoolId, String name, String gradeLevel, String academicYear, LocalDateTime createdAt) {
        this.id = id;
        this.schoolId = schoolId;
        this.name = name;
        this.gradeLevel = gradeLevel;
        this.academicYear = academicYear;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public static ClassEntityBuilder builder() {
        return new ClassEntityBuilder();
    }

    public static class ClassEntityBuilder {
        private Long id;
        private Long schoolId;
        private String name;
        private String gradeLevel;
        private String academicYear;
        private LocalDateTime createdAt = LocalDateTime.now();

        public ClassEntityBuilder id(Long id) { this.id = id; return this; }
        public ClassEntityBuilder schoolId(Long schoolId) { this.schoolId = schoolId; return this; }
        public ClassEntityBuilder name(String name) { this.name = name; return this; }
        public ClassEntityBuilder gradeLevel(String gradeLevel) { this.gradeLevel = gradeLevel; return this; }
        public ClassEntityBuilder academicYear(String academicYear) { this.academicYear = academicYear; return this; }
        public ClassEntityBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public ClassEntity build() {
            return new ClassEntity(id, schoolId, name, gradeLevel, academicYear, createdAt);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getSchoolId() { return schoolId; }
    public void setSchoolId(Long schoolId) { this.schoolId = schoolId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getGradeLevel() { return gradeLevel; }
    public void setGradeLevel(String gradeLevel) { this.gradeLevel = gradeLevel; }

    public String getAcademicYear() { return academicYear; }
    public void setAcademicYear(String academicYear) { this.academicYear = academicYear; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
