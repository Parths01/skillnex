package com.learnova.repository;

import com.learnova.model.Topic;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

@Repository
public interface TopicRepository extends JpaRepository<Topic, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select x from Topic x where x.id = :id")
    Optional<Topic> lockById(@Param("id") Long id);
    List<Topic> findBySubjectId(Long subjectId);
    List<Topic> findBySubjectIdOrderByOrderIndex(Long subjectId);
}
