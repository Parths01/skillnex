package com.learnova.repository;

import com.learnova.model.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

@Repository
public interface QuizRepository extends JpaRepository<Quiz, Long> {
    List<Quiz> findByTopicId(Long topicId);
    List<Quiz> findByIsActiveTrue();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT q FROM Quiz q WHERE q.id = :id")
    Optional<Quiz> findByIdForUpdate(@Param("id") Long id);

    @Query("""
        SELECT q FROM Quiz q WHERE EXISTS
        (SELECT t.id FROM Topic t, Subject s WHERE t.id = q.topicId AND s.id = t.subjectId
        AND s.teacherId = :teacher)
        """)
    Page<Quiz> findTeacherVisible(@Param("teacher") Long teacher, Pageable pageable);
}
