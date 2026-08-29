package com.learnova.repository;

import com.learnova.model.AINote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AINoteRepository extends JpaRepository<AINote, Long> {
    List<AINote> findByTopicId(Long topicId);
    List<AINote> findByGeneratedBy(Long generatedBy);
}
