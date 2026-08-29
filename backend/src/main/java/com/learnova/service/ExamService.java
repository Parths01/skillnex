package com.learnova.service;

import com.learnova.model.Exam;
import com.learnova.model.ExamAttempt;
import com.learnova.model.Question;
import com.learnova.model.ProctoringLog;
import com.learnova.repository.ExamAttemptRepository;
import com.learnova.repository.ExamRepository;
import com.learnova.repository.QuestionRepository;
import com.learnova.repository.ProctoringLogRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class ExamService {

    private final ExamRepository examRepository;
    private final ExamAttemptRepository attemptRepository;
    private final QuestionRepository questionRepository;
    private final ProctoringLogRepository proctoringLogRepository;

    public ExamService(ExamRepository examRepository,
                       ExamAttemptRepository attemptRepository,
                       QuestionRepository questionRepository,
                       ProctoringLogRepository proctoringLogRepository) {
        this.examRepository = examRepository;
        this.attemptRepository = attemptRepository;
        this.questionRepository = questionRepository;
        this.proctoringLogRepository = proctoringLogRepository;
    }

    public List<Exam> getAll() {
        return examRepository.findAll();
    }

    public Exam create(Exam exam) {
        if (exam.getStatus() == null) {
            exam.setStatus("active");
        }
        return examRepository.save(exam);
    }

    public Optional<Exam> getById(Long id) {
        return examRepository.findById(id);
    }

    public List<Exam> getBySubjectId(Long subjectId) {
        return examRepository.findBySubjectId(subjectId);
    }

    public List<Question> getQuestionsForExam(Long examId) {
        return questionRepository.findByExamId(examId);
    }

    public Optional<Exam> schedule(Long id) {
        return examRepository.findById(id).map(e -> {
            e.setStatus("scheduled");
            return examRepository.save(e);
        });
    }

    public ExamAttempt startAttempt(Long examId, Long studentId) {
        ExamAttempt attempt = ExamAttempt.builder()
                .examId(examId)
                .studentId(studentId)
                .score(0)
                .status("in_progress")
                .startedAt(LocalDateTime.now())
                .build();
        return attemptRepository.save(attempt);
    }

    public Optional<Map<String, Object>> submitAttempt(Long attemptId, Map<String, String> answers) {
        Optional<ExamAttempt> attemptOpt = attemptRepository.findById(attemptId);
        if (attemptOpt.isEmpty()) {
            return Optional.empty();
        }

        ExamAttempt attempt = attemptOpt.get();
        if ("completed".equalsIgnoreCase(attempt.getStatus())) {
            return getAttemptResult(attemptId);
        }

        List<Question> questions = questionRepository.findByExamId(attempt.getExamId());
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

        attempt.setScore(totalScore);
        attempt.setStatus("completed");
        attempt.setCompletedAt(LocalDateTime.now());
        attemptRepository.save(attempt);

        Exam exam = examRepository.findById(attempt.getExamId()).orElse(null);
        List<ProctoringLog> logs = proctoringLogRepository.findByExamAttemptId(attemptId);

        Map<String, Object> result = new HashMap<>();
        result.put("attemptId", attempt.getId());
        result.put("examId", attempt.getExamId());
        result.put("examTitle", exam != null ? exam.getTitle() : "Exam");
        result.put("studentId", attempt.getStudentId());
        result.put("score", totalScore);
        result.put("totalMarks", maxPossible > 0 ? maxPossible : (exam != null && exam.getTotalMarks() != null ? exam.getTotalMarks() : 100));
        double pct = maxPossible > 0 ? (totalScore * 100.0 / maxPossible) : 0;
        result.put("percentage", Math.round(pct * 100.0) / 100.0);
        result.put("status", attempt.getStatus());
        result.put("startedAt", attempt.getStartedAt());
        result.put("completedAt", attempt.getCompletedAt());
        result.put("review", reviewList);
        result.put("proctoringLogs", logs);

        return Optional.of(result);
    }

    public Optional<Map<String, Object>> getAttemptResult(Long attemptId) {
        Optional<ExamAttempt> attemptOpt = attemptRepository.findById(attemptId);
        if (attemptOpt.isEmpty()) {
            return Optional.empty();
        }

        ExamAttempt attempt = attemptOpt.get();
        Exam exam = examRepository.findById(attempt.getExamId()).orElse(null);
        List<Question> questions = questionRepository.findByExamId(attempt.getExamId());
        List<ProctoringLog> logs = proctoringLogRepository.findByExamAttemptId(attemptId);

        int maxPossible = questions.stream().mapToInt(q -> q.getMarks() != null ? q.getMarks() : 1).sum();
        int score = attempt.getScore() != null ? attempt.getScore() : 0;
        double pct = maxPossible > 0 ? (score * 100.0 / maxPossible) : 0;

        Map<String, Object> result = new HashMap<>();
        result.put("attemptId", attempt.getId());
        result.put("examId", attempt.getExamId());
        result.put("examTitle", exam != null ? exam.getTitle() : "Exam");
        result.put("studentId", attempt.getStudentId());
        result.put("score", score);
        result.put("totalMarks", maxPossible > 0 ? maxPossible : (exam != null && exam.getTotalMarks() != null ? exam.getTotalMarks() : 100));
        result.put("percentage", Math.round(pct * 100.0) / 100.0);
        result.put("status", attempt.getStatus());
        result.put("terminationReason", attempt.getTerminationReason());
        result.put("startedAt", attempt.getStartedAt());
        result.put("completedAt", attempt.getCompletedAt());
        result.put("questionsCount", questions.size());
        result.put("proctoringLogs", logs);

        return Optional.of(result);
    }

    public List<ExamAttempt> getStudentAttempts(Long studentId) {
        return attemptRepository.findByStudentId(studentId);
    }
}
