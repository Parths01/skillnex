package com.learnova.repository;

import com.learnova.model.Doubt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public interface DoubtRepository extends JpaRepository<Doubt, UUID> {
    List<Doubt> findByStudentId(UUID studentId);
    List<Doubt> findBySubjectId(UUID subjectId);
    List<Doubt> findByStudentIdAndStatus(UUID studentId, String status);
}
