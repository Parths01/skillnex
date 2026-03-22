package com.learnova.repository;

import com.learnova.model.ProctoringLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ProctoringLogRepository extends JpaRepository<ProctoringLog, Long> {
    List<ProctoringLog> findByExamAttemptId(Long examAttemptId);
    List<ProctoringLog> findByStudentId(Long studentId);
    long countByExamAttemptIdAndViolationType(Long examAttemptId, String violationType);
}
