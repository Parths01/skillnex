package com.learnova.service;

import com.learnova.model.Quiz;
import com.learnova.repository.QuizRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class QuizService {

    private final QuizRepository quizRepository;

    public QuizService(QuizRepository quizRepository) {
        this.quizRepository = quizRepository;
    }

    public Quiz createQuiz(Quiz quiz) {
        return quizRepository.save(quiz);
    }

    public Optional<Quiz> getQuiz(UUID id) {
        return quizRepository.findById(id);
    }

    public List<Quiz> getQuizzesByTopic(UUID topicId) {
        return quizRepository.findByTopicId(topicId);
    }

    public List<Quiz> getActiveQuizzes() {
        return quizRepository.findByIsActiveTrue();
    }
}
