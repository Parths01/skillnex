package com.learnova.repository;

import com.learnova.model.ExamAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface ExamAttemptRepository extends JpaRepository<ExamAttempt, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM ExamAttempt a WHERE a.id = :id")
    Optional<ExamAttempt> findByIdForUpdate(@Param("id") Long id);

    Optional<ExamAttempt> findFirstByExamIdAndStudentIdOrderByIdDesc(Long examId, Long studentId);
    List<ExamAttempt> findByStudentId(Long studentId);
    List<ExamAttempt> findByExamId(Long examId);
    List<ExamAttempt> findByStudentIdAndStatus(Long studentId, String status);
    Page<ExamAttempt> findByStudentId(Long studentId, Pageable pageable);
    Page<ExamAttempt> findByExamIdIn(List<Long> examIds, Pageable pageable);
}
