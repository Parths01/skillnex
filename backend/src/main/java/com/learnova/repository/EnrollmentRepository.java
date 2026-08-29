package com.learnova.repository;

import com.learnova.model.Enrollment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface EnrollmentRepository extends JpaRepository<Enrollment, Long> {
    List<Enrollment> findByStudentId(Long studentId);
    List<Enrollment> findByClassId(Long classId);
    List<Enrollment> findBySchoolId(Long schoolId);
    Optional<Enrollment> findByStudentIdAndClassId(Long studentId, Long classId);
    boolean existsByStudentIdAndClassId(Long studentId, Long classId);
}
