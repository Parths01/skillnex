package com.learnova.service;

import com.learnova.model.Question;
import com.learnova.model.Quiz;
import com.learnova.repository.QuestionRepository;
import com.learnova.repository.QuizRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class QuizService {

    private final QuizRepository quizRepository;
    private final QuestionRepository questionRepository;

    public QuizService(QuizRepository quizRepository, QuestionRepository questionRepository) {
        this.quizRepository = quizRepository;
        this.questionRepository = questionRepository;
    }

    public Quiz create(Quiz quiz) {
        return quizRepository.save(quiz);
    }

    public Optional<Quiz> getById(Long id) {
        return quizRepository.findById(id);
    }

    public List<Quiz> getByTopicId(Long topicId) {
        return quizRepository.findByTopicId(topicId);
    }

    public List<Question> getQuestionsForQuiz(Long quizId) {
        return questionRepository.findByQuizId(quizId);
    }

    public Map<String, Object> submitQuiz(Long quizId, Map<String, String> answers) {
        Quiz quiz = quizRepository.findById(quizId).orElse(null);
        List<Question> questions = questionRepository.findByQuizId(quizId);

        int totalScore = 0;
        int maxPossible = 0;
        List<Map<String, Object>> reviewList = new ArrayList<>();

        for (Question q : questions) {
            int qMarks = q.getMarks() != null ? q.getMarks() : 1;
            maxPossible += qMarks;

            String studentAns = answers != null ? answers.get(String.valueOf(q.getId())) : null;
            boolean isCorrect = studentAns != null && studentAns.trim().equalsIgnoreCase(q.getCorrectOption().trim());

            if (isCorrect) {
                totalScore += qMarks;
            }

            Map<String, Object> item = new HashMap<>();
            item.put("questionId", q.getId());
            item.put("questionText", q.getQuestionText());
            item.put("optionA", q.getOptionA());
            item.put("optionB", q.getOptionB());
            item.put("optionC", q.getOptionC());
            item.put("optionD", q.getOptionD());
            item.put("correctOption", q.getCorrectOption());
            item.put("studentAnswer", studentAns);
            item.put("isCorrect", isCorrect);
            item.put("marks", qMarks);
            reviewList.add(item);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("quizId", quizId);
        result.put("quizTitle", quiz != null ? quiz.getTitle() : "Quiz");
        result.put("score", totalScore);
        result.put("totalMarks", maxPossible > 0 ? maxPossible : (quiz != null && quiz.getTotalMarks() != null ? quiz.getTotalMarks() : questions.size()));
        double pct = maxPossible > 0 ? (totalScore * 100.0 / maxPossible) : 0;
        result.put("percentage", Math.round(pct * 100.0) / 100.0);
        result.put("review", reviewList);

        return result;
    }
}
