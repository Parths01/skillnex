package com.learnova.repository;

import com.learnova.model.CurriculumProgress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface CurriculumProgressRepository extends JpaRepository<CurriculumProgress, Long> {
    List<CurriculumProgress> findByStudentIdOrderByUpdatedAtDescChapterIdAsc(Long studentId);
    Optional<CurriculumProgress> findByStudentIdAndChapterId(Long studentId, String chapterId);

    // Serialize writes for one student even if their first chapter progress row does not exist yet.
    // PostgreSQL and the H2 integration profile both support this row-lock operation.
    @Query(value = "SELECT id FROM users WHERE id = :studentId AND role IN ('student','student_self','student_school') FOR UPDATE", nativeQuery = true)
    Optional<Long> lockStudent(@Param("studentId") Long studentId);
}
