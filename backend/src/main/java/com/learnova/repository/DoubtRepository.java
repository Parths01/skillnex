package com.learnova.repository;

import com.learnova.model.Doubt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface DoubtRepository extends JpaRepository<Doubt, Long> {
    List<Doubt> findByStudentId(Long studentId);
    @Query("select d from Doubt d, Subject s, Enrollment e where d.subjectId = s.id and s.teacherId = :teacherId and e.classId = s.classId and e.studentId = d.studentId order by d.createdAt desc, d.id desc")
    List<Doubt> findTeacherDoubts(@Param("teacherId") Long teacherId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from Doubt d where d.id = :id")
    Optional<Doubt> findForAnswer(@Param("id") Long id);
    List<Doubt> findBySubjectId(Long subjectId);
    List<Doubt> findByStudentIdAndStatus(Long studentId, String status);
}
