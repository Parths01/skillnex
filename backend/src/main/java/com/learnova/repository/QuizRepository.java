package com.learnova.repository;

import com.learnova.model.Quiz;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.UUID;

@Repository
public interface QuizRepository extends JpaRepository<Quiz, UUID> {
    List<Quiz> findByTopicId(UUID topicId);
    List<Quiz> findByIsActiveTrue();
}
