package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "proctoring_logs")
public class ProctoringLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "exam_attempt_id")
    private Long examAttemptId;

    @Column(name = "student_id")
    private Long studentId;

    @Column(name = "violation_type")
    private String violationType;

    @Column(name = "violation_message")
    private String violationMessage;

    @Column(name = "warning_count")
    private Integer warningCount = 1;

    @Column(name = "snapshot_url", columnDefinition = "TEXT")
    private String snapshotUrl;

    @Column(name = "logged_at")
    private LocalDateTime loggedAt = LocalDateTime.now();

    public ProctoringLog() {}

    public ProctoringLog(Long id, Long examAttemptId, Long studentId, String violationType, String violationMessage, Integer warningCount, String snapshotUrl, LocalDateTime loggedAt) {
        this.id = id;
        this.examAttemptId = examAttemptId;
        this.studentId = studentId;
        this.violationType = violationType;
        this.violationMessage = violationMessage;
        this.warningCount = warningCount != null ? warningCount : 1;
        this.snapshotUrl = snapshotUrl;
        this.loggedAt = loggedAt != null ? loggedAt : LocalDateTime.now();
    }

    public static ProctoringLogBuilder builder() {
        return new ProctoringLogBuilder();
    }

    public static class ProctoringLogBuilder {
        private Long id;
        private Long examAttemptId;
        private Long studentId;
        private String violationType;
        private String violationMessage;
        private Integer warningCount = 1;
        private String snapshotUrl;
        private LocalDateTime loggedAt = LocalDateTime.now();

        public ProctoringLogBuilder id(Long id) { this.id = id; return this; }
        public ProctoringLogBuilder examAttemptId(Long examAttemptId) { this.examAttemptId = examAttemptId; return this; }
        public ProctoringLogBuilder studentId(Long studentId) { this.studentId = studentId; return this; }
        public ProctoringLogBuilder violationType(String violationType) { this.violationType = violationType; return this; }
        public ProctoringLogBuilder violationMessage(String violationMessage) { this.violationMessage = violationMessage; return this; }
        public ProctoringLogBuilder warningCount(Integer warningCount) { this.warningCount = warningCount; return this; }
        public ProctoringLogBuilder snapshotUrl(String snapshotUrl) { this.snapshotUrl = snapshotUrl; return this; }
        public ProctoringLogBuilder loggedAt(LocalDateTime loggedAt) { this.loggedAt = loggedAt; return this; }

        public ProctoringLog build() {
            return new ProctoringLog(id, examAttemptId, studentId, violationType, violationMessage, warningCount, snapshotUrl, loggedAt);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getExamAttemptId() { return examAttemptId; }
    public void setExamAttemptId(Long examAttemptId) { this.examAttemptId = examAttemptId; }

    public Long getStudentId() { return studentId; }
    public void setStudentId(Long studentId) { this.studentId = studentId; }

    public String getViolationType() { return violationType; }
    public void setViolationType(String violationType) { this.violationType = violationType; }

    public String getViolationMessage() { return violationMessage; }
    public void setViolationMessage(String violationMessage) { this.violationMessage = violationMessage; }

    public Integer getWarningCount() { return warningCount; }
    public void setWarningCount(Integer warningCount) { this.warningCount = warningCount; }

    public String getSnapshotUrl() { return snapshotUrl; }
    public void setSnapshotUrl(String snapshotUrl) { this.snapshotUrl = snapshotUrl; }

    public LocalDateTime getLoggedAt() { return loggedAt; }
    public void setLoggedAt(LocalDateTime loggedAt) { this.loggedAt = loggedAt; }
}
