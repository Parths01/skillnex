package com.learnova.repository;

import com.learnova.model.ProctoringLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ProctoringLogRepository extends JpaRepository<ProctoringLog, UUID> {
    List<ProctoringLog> findByExamAttemptId(UUID examAttemptId);
    List<ProctoringLog> findByStudentId(UUID studentId);
    List<ProctoringLog> findByExamAttemptIdAndViolationType(UUID examAttemptId, String violationType);
    long countByExamAttemptIdAndViolationType(UUID examAttemptId, String violationType);
}
