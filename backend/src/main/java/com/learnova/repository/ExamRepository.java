package com.learnova.repository;

import com.learnova.model.Exam;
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
public interface ExamRepository extends JpaRepository<Exam, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Exam e WHERE e.id = :id")
    Optional<Exam> findByIdForUpdate(@Param("id") Long id);

    List<Exam> findBySubjectId(Long subjectId);
    Page<Exam> findBySubjectId(Long subjectId, Pageable pageable);
    List<Exam> findByStatus(String status);
    List<Exam> findByCreatedBy(Long createdBy);

    @Query("""
        SELECT e FROM Exam e WHERE ((e.subjectId IS NULL AND e.createdBy = :teacher) OR EXISTS
            (SELECT s.id FROM Subject s WHERE s.id = e.subjectId AND s.teacherId = :teacher))
        AND (:subject IS NULL OR e.subjectId = :subject)
        """)
    Page<Exam> findTeacherVisible(@Param("teacher") Long teacher, @Param("subject") Long subject, Pageable pageable);

    @Query("""
        SELECT e FROM Exam e WHERE (e.subjectId IS NULL AND e.createdBy = :teacher)
            OR EXISTS (SELECT s.id FROM Subject s WHERE s.id = e.subjectId AND s.teacherId = :teacher)
        """)
    List<Exam> findTeacherOwnedForResults(@Param("teacher") Long teacher);

    @Query("""
        SELECT e FROM Exam e WHERE (e.status IN ('active','scheduled') OR
            (e.status = 'completed' AND EXISTS (SELECT a.id FROM ExamAttempt a WHERE a.examId = e.id AND a.studentId = :student)))
        AND (:subject IS NULL OR e.subjectId = :subject)
        AND (e.subjectId IS NULL OR EXISTS (SELECT s.id FROM Subject s
            WHERE s.id = e.subjectId AND (s.classId IS NULL OR EXISTS
                (SELECT en.id FROM Enrollment en WHERE en.classId = s.classId AND en.studentId = :student))))
        """)
    Page<Exam> findStudentVisible(@Param("student") Long student, @Param("subject") Long subject, Pageable pageable);
}
