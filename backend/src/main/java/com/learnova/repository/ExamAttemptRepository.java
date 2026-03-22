package com.learnova.repository;

import com.learnova.model.ExamAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, UUID> {
    List<ExamAttempt> findByStudentId(UUID studentId);
    List<ExamAttempt> findByExamId(UUID examId);
    List<ExamAttempt> findByStudentIdAndStatus(UUID studentId, String status);
}
