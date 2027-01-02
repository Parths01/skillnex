package com.learnova.repository;

import com.learnova.model.Question;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Modifying;

@Repository
public interface QuestionRepository extends JpaRepository<Question, Long> {
    List<Question> findByQuizId(Long quizId);
    List<Question> findByExamId(Long examId);
    Page<Question> findByExamId(Long examId, Pageable pageable);
    List<Question> findBySubjectIdAndExamIdIsNull(Long subjectId);
    Page<Question> findBySubjectIdAndExamIdIsNull(Long subjectId, Pageable pageable);
    Page<Question> findBySubjectIdAndExamIdIsNullAndQuizIdIsNull(Long subjectId, Pageable pageable);
    @Query("""
        SELECT q FROM Question q WHERE q.subjectId = :subject AND q.examId IS NULL AND q.quizId IS NULL
        AND (:topic = 0 OR (:topic = -1 AND q.practiceTopicId IS NULL) OR q.practiceTopicId = :topic)
        AND (:difficulty = '' OR (:difficulty = 'unrated' AND q.practiceDifficulty IS NULL)
            OR q.practiceDifficulty = :difficulty)
        AND (:marks = 0 OR q.marks = :marks)
        AND LOWER(q.questionText) LIKE :pattern ESCAPE '!'
        """)
    Page<Question> findPracticeBank(@Param("subject") Long subjectId, @Param("topic") Long topic,
            @Param("difficulty") String difficulty, @Param("marks") Integer marks, @Param("pattern") String pattern,
            Pageable pageable);
    long countByExamId(Long examId);
    long countByQuizId(Long quizId);

    @Modifying
    @Query("DELETE FROM Question q WHERE q.examId = :id")
    void deleteForExam(@Param("id") Long examId);

    @Modifying
    @Query("DELETE FROM Question q WHERE q.quizId = :id")
    void deleteForQuiz(@Param("id") Long quizId);

    @Query("""
        SELECT q FROM Question q WHERE
        (q.examId IS NOT NULL AND EXISTS (SELECT e.id FROM Exam e WHERE e.id = q.examId AND
            ((e.subjectId IS NULL AND e.createdBy = :teacher) OR EXISTS (SELECT s.id FROM Subject s WHERE s.id = e.subjectId AND s.teacherId = :teacher))))
        OR (q.examId IS NULL AND q.quizId IS NOT NULL AND EXISTS (SELECT z.id FROM Quiz z WHERE z.id = q.quizId AND
            EXISTS (SELECT t.id FROM Topic t, Subject s WHERE t.id = z.topicId AND s.id = t.subjectId AND s.teacherId = :teacher)))
        OR (q.examId IS NULL AND q.quizId IS NULL AND EXISTS
            (SELECT s.id FROM Subject s WHERE s.id = q.subjectId AND s.teacherId = :teacher))
        """)
    Page<Question> findTeacherVisible(@Param("teacher") Long teacher, Pageable pageable);
}
