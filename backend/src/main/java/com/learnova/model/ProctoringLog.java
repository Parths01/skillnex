package com.learnova.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "proctoring_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProctoringLog {
    @Id
    @GeneratedValue
    private UUID id;

    @Column(name = "exam_attempt_id")
    private UUID examAttemptId;

    @Column(name = "student_id")
    private UUID studentId;

    @Column(name = "violation_type")
    private String violationType; // face_not_found, multiple_faces, tab_switch, fullscreen_exit

    @Column(name = "violation_message")
    private String violationMessage;

    @Column(name = "warning_count")
    private Integer warningCount = 0;

    @Column(name = "snapshot_url")
    private String snapshotUrl;

    @Column(name = "logged_at")
    private LocalDateTime loggedAt = LocalDateTime.now();
}
