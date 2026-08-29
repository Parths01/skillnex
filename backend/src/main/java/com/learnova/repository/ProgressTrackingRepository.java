package com.learnova.repository;

import com.learnova.model.ProgressTracking;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProgressTrackingRepository extends JpaRepository<ProgressTracking, Long> {
    List<ProgressTracking> findByStudentId(Long studentId);
    Optional<ProgressTracking> findByStudentIdAndSubjectId(Long studentId, Long subjectId);
}
