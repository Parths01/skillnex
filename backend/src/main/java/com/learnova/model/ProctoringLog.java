package com.learnova.model;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "proctoring_logs")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProctoringLog {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "exam_attempt_id")
    private Long examAttemptId;

    @Column(name = "student_id")
    private Long studentId;

    @Column(name = "violation_type")
    private String violationType; // face_not_found, multiple_faces, tab_switch, fullscreen_exit

    @Column(name = "violation_message")
    private String violationMessage;

    @Builder.Default
    @Column(name = "warning_count")
    private Integer warningCount = 1;

    @Column(name = "snapshot_url", columnDefinition = "TEXT")
    private String snapshotUrl;

    @Builder.Default
    @Column(name = "logged_at")
    private LocalDateTime loggedAt = LocalDateTime.now();
}
