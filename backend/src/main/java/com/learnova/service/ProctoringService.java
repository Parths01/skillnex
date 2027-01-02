package com.learnova.service;

import com.learnova.dto.ProctoringLogRequest;
import com.learnova.model.ProctoringLog;
import com.learnova.repository.ExamAttemptRepository;
import com.learnova.repository.ProctoringLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class ProctoringService {
    private final ProctoringLogRepository proctoringLogRepository;
    private final ExamAttemptRepository examAttemptRepository;

    public ProctoringService(ProctoringLogRepository proctoringLogRepository,
                             ExamAttemptRepository examAttemptRepository) {
        this.proctoringLogRepository = proctoringLogRepository;
        this.examAttemptRepository = examAttemptRepository;
    }

    public ProctoringLog logViolation(ProctoringLogRequest request) {
        ProctoringLog log = ProctoringLog.builder()
            .examAttemptId(request.getExamAttemptId())
            .studentId(request.getStudentId())
            .violationType(request.getViolationType())
            .violationMessage(request.getViolationMessage())
            .warningCount(request.getWarningCount() != null ? request.getWarningCount() : 1)
            .snapshotUrl(request.getSnapshotUrl())
            .build();
        return proctoringLogRepository.save(log);
    }

    @Transactional
    public void terminateExam(Long attemptId, String reason) {
        examAttemptRepository.findByIdForUpdate(attemptId).ifPresent(a -> {
            if (!"in_progress".equals(a.getStatus())) return;
            a.setStatus("terminated");
            a.setTerminationReason(reason);
            a.setScore(0);
            a.setCompletedAt(java.time.LocalDateTime.now());
            examAttemptRepository.save(a);
        });
    }

    public List<ProctoringLog> getLogsForAttempt(Long attemptId) {
        return proctoringLogRepository.findByExamAttemptId(attemptId);
    }
}
