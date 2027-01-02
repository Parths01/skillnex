package com.learnova.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "questions")
public class Question {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "quiz_id")
    private Long quizId;

    @Column(name = "exam_id")
    private Long examId;

    @Column(name = "subject_id")
    private Long subjectId;

    @Column(name = "practice_topic_id")
    private Long practiceTopicId;

    @Column(name = "practice_difficulty", length = 12)
    private String practiceDifficulty;

    @Column(name = "question_text", nullable = false, length = 4000)
    private String questionText;

    @Column(name = "option_a", nullable = false, length = 1000)
    private String optionA;

    @Column(name = "option_b", nullable = false, length = 1000)
    private String optionB;

    @Column(name = "option_c", length = 1000)
    private String optionC;

    @Column(name = "option_d", length = 1000)
    private String optionD;

    @Column(name = "correct_option", nullable = false)
    private String correctOption; // A, B, C, or D

    private Integer marks = 1;

    @Column(name = "created_at")
    private LocalDateTime createdAt = LocalDateTime.now();

    public Question() {}

    public Question(Long id, Long quizId, Long examId, String questionText, String optionA, String optionB, String optionC, String optionD, String correctOption, Integer marks, LocalDateTime createdAt) {
        this.id = id;
        this.quizId = quizId;
        this.examId = examId;
        this.questionText = questionText;
        this.optionA = optionA;
        this.optionB = optionB;
        this.optionC = optionC;
        this.optionD = optionD;
        this.correctOption = correctOption;
        this.marks = marks != null ? marks : 1;
        this.createdAt = createdAt != null ? createdAt : LocalDateTime.now();
    }

    public static QuestionBuilder builder() {
        return new QuestionBuilder();
    }

    public static class QuestionBuilder {
        private Long id;
        private Long quizId;
        private Long examId;
        private String questionText;
        private String optionA;
        private String optionB;
        private String optionC;
        private String optionD;
        private String correctOption;
        private Integer marks = 1;
        private LocalDateTime createdAt = LocalDateTime.now();

        public QuestionBuilder id(Long id) { this.id = id; return this; }
        public QuestionBuilder quizId(Long quizId) { this.quizId = quizId; return this; }
        public QuestionBuilder examId(Long examId) { this.examId = examId; return this; }
        public QuestionBuilder questionText(String questionText) { this.questionText = questionText; return this; }
        public QuestionBuilder optionA(String optionA) { this.optionA = optionA; return this; }
        public QuestionBuilder optionB(String optionB) { this.optionB = optionB; return this; }
        public QuestionBuilder optionC(String optionC) { this.optionC = optionC; return this; }
        public QuestionBuilder optionD(String optionD) { this.optionD = optionD; return this; }
        public QuestionBuilder correctOption(String correctOption) { this.correctOption = correctOption; return this; }
        public QuestionBuilder marks(Integer marks) { this.marks = marks; return this; }
        public QuestionBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }

        public Question build() {
            return new Question(id, quizId, examId, questionText, optionA, optionB, optionC, optionD, correctOption, marks, createdAt);
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getQuizId() { return quizId; }
    public void setQuizId(Long quizId) { this.quizId = quizId; }

    public Long getExamId() { return examId; }
    public void setExamId(Long examId) { this.examId = examId; }

    public Long getSubjectId() { return subjectId; }
    public void setSubjectId(Long subjectId) { this.subjectId = subjectId; }

    public Long getPracticeTopicId() { return practiceTopicId; }
    public void setPracticeTopicId(Long practiceTopicId) { this.practiceTopicId = practiceTopicId; }
    public String getPracticeDifficulty() { return practiceDifficulty; }
    public void setPracticeDifficulty(String practiceDifficulty) { this.practiceDifficulty = practiceDifficulty; }

    public String getQuestionText() { return questionText; }
    public void setQuestionText(String questionText) { this.questionText = questionText; }

    public String getOptionA() { return optionA; }
    public void setOptionA(String optionA) { this.optionA = optionA; }

    public String getOptionB() { return optionB; }
    public void setOptionB(String optionB) { this.optionB = optionB; }

    public String getOptionC() { return optionC; }
    public void setOptionC(String optionC) { this.optionC = optionC; }

    public String getOptionD() { return optionD; }
    public void setOptionD(String optionD) { this.optionD = optionD; }

    public String getCorrectOption() { return correctOption; }
    public void setCorrectOption(String correctOption) { this.correctOption = correctOption; }

    public Integer getMarks() { return marks; }
    public void setMarks(Integer marks) { this.marks = marks; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
