package com.learnova.repository;

import com.learnova.model.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Long> {
    List<Question> findByQuizId(Long quizId);
    List<Question> findByExamId(Long examId);
    Page<Question> findByExamId(Long examId, Pageable pageable);
    List<Question> findBySubjectIdAndExamIdIsNull(Long subjectId);
    Page<Question> findBySubjectIdAndExamIdIsNull(Long subjectId, Pageable pageable);
    Page<Question> findBySubjectIdAndExamIdIsNullAndQuizIdIsNull(Long subjectId, Pageable pageable);
}
