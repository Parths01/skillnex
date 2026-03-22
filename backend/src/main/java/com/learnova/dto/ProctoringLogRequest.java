package com.learnova.dto;

import lombok.Data;

@Data
public class ProctoringLogRequest {
    private Long examAttemptId;
    private Long studentId;
    private String violationType;
    private String violationMessage;
    private Integer warningCount;
    private String snapshotUrl;
}
