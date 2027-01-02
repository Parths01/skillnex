package com.learnova.service;

import com.learnova.model.Question;
import com.learnova.dto.CreateQuizRequest;
import com.learnova.exception.ResourceNotFoundException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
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

    @Transactional
    public Quiz createDraft(CreateQuizRequest request, Long teacherId, Long subjectId) {
        Quiz quiz = new Quiz();
        quiz.setCreatedBy(teacherId);
        quiz.setIsActive(false);
        return saveDraft(quiz, request, subjectId);
    }

    @Transactional
    public Quiz updateDraft(Long id, CreateQuizRequest request, Long subjectId) {
        Quiz quiz = quizRepository.findByIdForUpdate(id).orElseThrow(ResourceNotFoundException::new);
        if (Boolean.TRUE.equals(quiz.getIsActive())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Published quiz cannot be edited");
        if (!Objects.equals(quiz.getTopicId(), request.topicId()) && request.questions() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Changing topic requires replacing questions");
        }
        return saveDraft(quiz, request, subjectId);
    }

    private Quiz saveDraft(Quiz quiz, CreateQuizRequest request, Long subjectId) {
        quiz.setTitle(request.title());
        quiz.setTopicId(request.topicId());
        quiz.setDurationMinutes(request.durationMinutes() == null ? 15 : request.durationMinutes());
        quiz.setTotalMarks(0);
        var saved = quizRepository.saveAndFlush(quiz);
        if (request.questions() != null) {
            var items = request.questions().stream()
                    .map(q -> AssessmentQuestionService.nested(q, null, saved.getId(), subjectId)).toList();
            questionRepository.deleteForQuiz(saved.getId());
            questionRepository.saveAllAndFlush(items);
        }
        var items = questionRepository.findByQuizId(saved.getId());
        saved.setTotalMarks(items.stream().mapToInt(q -> q.getMarks() == null ? 1 : q.getMarks()).sum());
        if (Boolean.TRUE.equals(request.isActive())) {
            saved.setTotalMarks(AssessmentQuestionService.validateAndTotal(items));
            saved.setIsActive(true);
        }
        return quizRepository.save(saved);
    }

    @Transactional
    public Quiz publish(Long id) {
        Quiz quiz = quizRepository.findByIdForUpdate(id).orElseThrow(ResourceNotFoundException::new);
        if (Boolean.TRUE.equals(quiz.getIsActive())) return quiz;
        quiz.setTotalMarks(AssessmentQuestionService.validateAndTotal(questionRepository.findByQuizId(id)));
        quiz.setIsActive(true);
        return quizRepository.save(quiz);
    }

    public Page<Quiz> findTeacherVisible(Long teacherId, Pageable pageable) {
        return quizRepository.findTeacherVisible(teacherId, pageable);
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
            if (studentAns != null) {
                studentAns = studentAns.trim().toUpperCase(Locale.ROOT);
                if (!Set.of("A", "B", "C", "D").contains(studentAns)) studentAns = null;
            }
            boolean isCorrect = studentAns != null && q.getCorrectOption() != null && studentAns.equalsIgnoreCase(q.getCorrectOption().trim());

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
        result.put("assessmentMode", "practice");

        return result;
    }
}
