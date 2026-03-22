package com.learnova.service;

import com.learnova.model.Quiz;
import com.learnova.repository.QuizRepository;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
public class QuizService {
    private final QuizRepository quizRepository;
    public QuizService(QuizRepository quizRepository) { this.quizRepository = quizRepository; }

    public Quiz create(Quiz quiz) { return quizRepository.save(quiz); }
    public Optional<Quiz> getById(Long id) { return quizRepository.findById(id); }
    public List<Quiz> getByTopicId(Long topicId) { return quizRepository.findByTopicId(topicId); }
}
