package com.learnova.dto;

public class ProctoringLogRequest {
    private Long examAttemptId;
    private Long studentId;
    private String violationType;
    private String violationMessage;
    private Integer warningCount;
    private String snapshotUrl;

    public ProctoringLogRequest() {}

    public ProctoringLogRequest(Long examAttemptId, Long studentId, String violationType, String violationMessage, Integer warningCount, String snapshotUrl) {
        this.examAttemptId = examAttemptId;
        this.studentId = studentId;
        this.violationType = violationType;
        this.violationMessage = violationMessage;
        this.warningCount = warningCount;
        this.snapshotUrl = snapshotUrl;
    }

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
}
