package com.learnova.repository;

import com.learnova.model.TopicCompletion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface TopicCompletionRepository extends JpaRepository<TopicCompletion, Long> {
    Optional<TopicCompletion> findByStudentIdAndTopicId(Long studentId, Long topicId);
    List<TopicCompletion> findByStudentId(Long studentId);

    // Lock the stable student row to serialize concurrent completion and aggregate updates,
    // including when no progress or completion records have yet been created.
    @Query(value = "SELECT id FROM users WHERE id = :studentId AND role IN ('student','student_self','student_school') FOR UPDATE", nativeQuery = true)
    Optional<Long> lockStudent(@Param("studentId") Long studentId);
}
