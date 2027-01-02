package com.learnova.repository;

import com.learnova.model.Subject;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface SubjectRepository extends JpaRepository<Subject, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select x from Subject x where x.id = :id")
    Optional<Subject> lockById(@Param("id") Long id);
    List<Subject> findByClassId(Long classId);
    List<Subject> findByTeacherId(Long teacherId);
}
