package com.learnova.repository;

import com.learnova.model.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Long> {
    List<Question> findByQuizId(Long quizId);
    List<Question> findByExamId(Long examId);
    List<Question> findBySubjectIdAndExamIdIsNull(Long subjectId);
}
