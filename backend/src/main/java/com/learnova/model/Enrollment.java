package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "enrollments", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"student_id", "class_id"})
})
public class Enrollment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "student_id", nullable = false)
    private Long studentId;

    @Column(name = "class_id", nullable = false)
    private Long classId;

    @Column(name = "school_id", nullable = false)
    private Long schoolId;

    @Column(name = "enrolled_at")
    private LocalDateTime enrolledAt = LocalDateTime.now();

    public Enrollment() {}

    public Enrollment(Long id, Long studentId, Long classId, Long schoolId, LocalDateTime enrolledAt) {
        this.id = id;
        this.studentId = studentId;
        this.classId = classId;
        this.schoolId = schoolId;
        this.enrolledAt = enrolledAt != null ? enrolledAt : LocalDateTime.now();
    }

    public static EnrollmentBuilder builder() {
        return new EnrollmentBuilder();
    }

    public static class EnrollmentBuilder {
        private Long id;
        private Long studentId;
        private Long classId;
        private Long schoolId;
        private LocalDateTime enrolledAt = LocalDateTime.now();

        public EnrollmentBuilder id(Long id) { this.id = id; return this; }
        public EnrollmentBuilder studentId(Long studentId) { this.studentId = studentId; return this; }
        public EnrollmentBuilder classId(Long classId) { this.classId = classId; return this; }
        public EnrollmentBuilder schoolId(Long schoolId) { this.schoolId = schoolId; return this; }
        public EnrollmentBuilder enrolledAt(LocalDateTime enrolledAt) { this.enrolledAt = enrolledAt; return this; }

        public Enrollment build() {
            return new Enrollment(id, studentId, classId, schoolId, enrolledAt);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public Long getClassId() { return classId; }
    public void setClassId(Long classId) { this.classId = classId; }

    public Long getSchoolId() { return schoolId; }
    public void setSchoolId(Long schoolId) { this.schoolId = schoolId; }

    public LocalDateTime getEnrolledAt() { return enrolledAt; }
    public void setEnrolledAt(LocalDateTime enrolledAt) { this.enrolledAt = enrolledAt; }
}
