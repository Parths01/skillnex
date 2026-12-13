package com.learnova.repository;

import com.learnova.model.ExamAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, Long> {
    List<ExamAttempt> findByStudentId(Long studentId);
    List<ExamAttempt> findByExamId(Long examId);
    List<ExamAttempt> findByStudentIdAndStatus(Long studentId, String status);
    Page<ExamAttempt> findByStudentId(Long studentId, Pageable pageable);
    Page<ExamAttempt> findByExamIdIn(List<Long> examIds, Pageable pageable);
}
