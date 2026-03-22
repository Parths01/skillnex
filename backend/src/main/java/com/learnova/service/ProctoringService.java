package com.learnova.service;

import com.learnova.dto.ProctoringLogRequest;
import com.learnova.model.ProctoringLog;
import com.learnova.repository.ExamAttemptRepository;
import com.learnova.repository.ProctoringLogRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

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

    public void terminateExam(UUID attemptId, String reason) {
        examAttemptRepository.findById(attemptId).ifPresent(attempt -> {
            attempt.setStatus("terminated");
            attempt.setTerminationReason(reason);
            examAttemptRepository.save(attempt);
        });
    }

    public List<ProctoringLog> getLogsForAttempt(UUID attemptId) {
        return proctoringLogRepository.findByExamAttemptId(attemptId);
    }
}
