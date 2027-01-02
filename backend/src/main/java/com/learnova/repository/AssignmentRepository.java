package com.learnova.repository;

import com.learnova.model.Assignment;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.Optional;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Assignment a WHERE a.id = :id")
    Optional<Assignment> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT a FROM Assignment a WHERE a.teacherId = :teacherId AND EXISTS " +
            "(SELECT s.id FROM Subject s WHERE s.id=a.subjectId AND s.teacherId=a.teacherId AND s.classId=a.classId) " +
            "ORDER BY a.dueAt DESC, a.id DESC")
    Slice<Assignment> findTeacherAssignments(@Param("teacherId") Long teacherId, Pageable page);

    @Query("SELECT a FROM Assignment a WHERE a.classId IN :classIds AND a.status='PUBLISHED' AND EXISTS " +
            "(SELECT s.id FROM Subject s WHERE s.id=a.subjectId AND s.teacherId=a.teacherId AND s.classId=a.classId) " +
            "AND EXISTS (SELECT u.id FROM User u WHERE u.id=a.teacherId AND u.isActive=true AND u.role='teacher') " +
            "ORDER BY a.dueAt ASC, a.id ASC")
    Slice<Assignment> findEnrolledAssignments(@Param("classIds") Collection<Long> classIds, Pageable page);
}
