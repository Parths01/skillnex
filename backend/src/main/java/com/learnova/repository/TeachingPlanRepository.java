package com.learnova.repository;

import com.learnova.model.TeachingPlan;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface TeachingPlanRepository extends JpaRepository<TeachingPlan, Long> {
    @Query("""
      SELECT p FROM TeachingPlan p WHERE p.teacherId = :teacher AND p.classId = :classId
      AND EXISTS (SELECT s.id FROM Subject s WHERE s.classId = p.classId AND s.teacherId = :teacher)
    """)
    Page<TeachingPlan> findAssignedPlans(@Param("teacher") Long teacher, @Param("classId") Long classId, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM TeachingPlan p WHERE p.id = :id AND p.teacherId = :teacher")
    Optional<TeachingPlan> lockOwned(@Param("id") Long id, @Param("teacher") Long teacher);
}
