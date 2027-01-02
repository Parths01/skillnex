package com.learnova.repository;

import com.learnova.model.AssignmentSubmission;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Slice;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface AssignmentSubmissionRepository extends JpaRepository<AssignmentSubmission, Long> {
    Optional<AssignmentSubmission> findByAssignmentIdAndStudentId(Long assignmentId, Long studentId);
    Optional<AssignmentSubmission> findByIdAndAssignmentId(Long id, Long assignmentId);
    long countByAssignmentId(Long assignmentId);

    @Query("SELECT s FROM AssignmentSubmission s WHERE s.assignmentId=:assignmentId " +
            "AND EXISTS (SELECT e.id FROM Enrollment e WHERE e.classId=:classId AND e.studentId=s.studentId) " +
            "AND EXISTS (SELECT u.id FROM User u WHERE u.id=s.studentId AND u.isActive=true " +
            "AND LOWER(u.role) IN ('student','student_self','student_school')) ORDER BY s.submittedAt ASC, s.id ASC")
    Slice<AssignmentSubmission> findActiveEnrolledSubmissions(@Param("assignmentId") Long assignmentId,
                                                            @Param("classId") Long classId, Pageable page);

    @Query("SELECT COUNT(s) FROM AssignmentSubmission s WHERE s.assignmentId=:assignmentId " +
            "AND EXISTS (SELECT e.id FROM Enrollment e WHERE e.classId=:classId AND e.studentId=s.studentId) " +
            "AND EXISTS (SELECT u.id FROM User u WHERE u.id=s.studentId AND u.isActive=true " +
            "AND LOWER(u.role) IN ('student','student_self','student_school'))")
    long countActiveEnrolledSubmissions(@Param("assignmentId") Long assignmentId, @Param("classId") Long classId);
}
