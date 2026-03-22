package com.learnova.dto;

import lombok.Data;
import java.util.UUID;

@Data
public class ProctoringLogRequest {
    private UUID examAttemptId;
    private UUID studentId;
    private String violationType; // face_not_found, multiple_faces, tab_switch, fullscreen_exit
    private String violationMessage;
    private Integer warningCount;
    private String snapshotUrl;
}
