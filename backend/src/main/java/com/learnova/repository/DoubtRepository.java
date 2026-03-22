package com.learnova.repository;

import com.learnova.model.Doubt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface DoubtRepository extends JpaRepository<Doubt, Long> {
    List<Doubt> findByStudentId(Long studentId);
    List<Doubt> findBySubjectId(Long subjectId);
    List<Doubt> findByStudentIdAndStatus(Long studentId, String status);
}
