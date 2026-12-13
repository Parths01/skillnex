package com.learnova.service;

import com.learnova.model.Exam;
import com.learnova.model.ExamAttempt;
import com.learnova.model.Question;
import com.learnova.model.ProctoringLog;
import com.learnova.model.Subject;
import com.learnova.model.User;
import com.learnova.repository.ExamAttemptRepository;
import com.learnova.repository.ExamRepository;
import com.learnova.repository.QuestionRepository;
import com.learnova.repository.ProctoringLogRepository;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class ExamService {

    private final ExamRepository examRepository;
    private final ExamAttemptRepository attemptRepository;
    private final QuestionRepository questionRepository;
    private final ProctoringLogRepository proctoringLogRepository;
    private final SubjectRepository subjectRepository;
    private final UserRepository userRepository;

    public ExamService(ExamRepository examRepository,
                       ExamAttemptRepository attemptRepository,
                       QuestionRepository questionRepository,
                       ProctoringLogRepository proctoringLogRepository,
                       SubjectRepository subjectRepository,
                       UserRepository userRepository) {
        this.examRepository = examRepository;
        this.attemptRepository = attemptRepository;
        this.questionRepository = questionRepository;
        this.proctoringLogRepository = proctoringLogRepository;
        this.subjectRepository = subjectRepository;
        this.userRepository = userRepository;
    }

    public List<Exam> getAll() {
        return examRepository.findAll();
    }

    public Page<Exam> getAll(Pageable pageable) {
        return examRepository.findAll(pageable);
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

    public Page<Exam> getBySubjectId(Long subjectId, Pageable pageable) {
        return examRepository.findBySubjectId(subjectId, pageable);
    }

    public List<Map<String, Object>> getQuestionsForExam(Long examId) {
        return questionRepository.findByExamId(examId).stream().map(this::questionResponse).toList();
    }

    public Page<Map<String, Object>> getQuestionsForExam(Long examId, Pageable pageable) {
        return questionRepository.findByExamId(examId, pageable).map(this::questionResponse);
    }

    private Map<String, Object> questionResponse(Question q) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", q.getId());
            item.put("examId", q.getExamId());
            item.put("questionText", q.getQuestionText());
            item.put("optionA", q.getOptionA());
            item.put("optionB", q.getOptionB());
            item.put("optionC", q.getOptionC());
            item.put("optionD", q.getOptionD());
            item.put("marks", q.getMarks());
            return item;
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
            boolean isCorrect = studentAns != null && q.getCorrectOption() != null
                    && studentAns.trim().equalsIgnoreCase(q.getCorrectOption().trim());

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
        result.put("reviewItems", reviewList.stream().map(item -> {
            Map<String, Object> review = new HashMap<>(item);
            review.put("correctAnswer", review.remove("correctOption"));
            return review;
        }).toList());
        result.put("correctAnswers", reviewList.stream().filter(item -> Boolean.TRUE.equals(item.get("isCorrect"))).count());
        result.put("wrongAnswers", reviewList.stream().filter(item -> !Boolean.TRUE.equals(item.get("isCorrect"))).count());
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

    public Page<ExamAttempt> getStudentAttempts(Long studentId, Pageable pageable) {
        return attemptRepository.findByStudentId(studentId, pageable);
    }

    public List<Map<String, Object>> getTeacherResults(Long teacherId) {
        Map<Long, String> subjectNames = new HashMap<>();
        for (Subject subject : subjectRepository.findByTeacherId(teacherId)) {
            subjectNames.put(subject.getId(), subject.getName());
        }

        List<Map<String, Object>> results = new ArrayList<>();
        for (Exam exam : examRepository.findByCreatedBy(teacherId)) {
            String subjectName = subjectNames.getOrDefault(exam.getSubjectId(), "Unknown subject");
            List<Question> questions = questionRepository.findByExamId(exam.getId());
            int totalMarks = questions.stream().mapToInt(q -> q.getMarks() != null ? q.getMarks() : 1).sum();
            if (totalMarks == 0 && exam.getTotalMarks() != null) totalMarks = exam.getTotalMarks();

            for (ExamAttempt attempt : attemptRepository.findByExamId(exam.getId())) {
                User student = attempt.getStudentId() == null ? null : userRepository.findById(attempt.getStudentId()).orElse(null);
                int score = attempt.getScore() != null ? attempt.getScore() : 0;
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("attemptId", attempt.getId());
                row.put("examId", exam.getId());
                row.put("examTitle", exam.getTitle());
                row.put("subjectId", exam.getSubjectId());
                row.put("subjectName", subjectName);
                row.put("studentId", attempt.getStudentId());
                row.put("studentName", student != null && student.getFullName() != null ? student.getFullName() : "Student " + attempt.getStudentId());
                row.put("score", score);
                row.put("totalMarks", totalMarks);
                row.put("percentage", totalMarks > 0 ? Math.round(score * 10000.0 / totalMarks) / 100.0 : 0);
                row.put("status", attempt.getStatus());
                row.put("completedAt", attempt.getCompletedAt());
                results.add(row);
            }
        }
        return results;
    }

    public Page<Map<String, Object>> getTeacherResults(Long teacherId, Pageable pageable) {
        List<Exam> exams = examRepository.findByCreatedBy(teacherId);
        if (exams.isEmpty()) {
            return Page.empty(pageable);
        }

        Map<Long, Exam> examsById = new HashMap<>();
        exams.forEach(exam -> examsById.put(exam.getId(), exam));
        Map<Long, String> subjectNames = new HashMap<>();
        for (Subject subject : subjectRepository.findByTeacherId(teacherId)) {
            subjectNames.put(subject.getId(), subject.getName());
        }

        Page<ExamAttempt> attempts = attemptRepository.findByExamIdIn(
                exams.stream().map(Exam::getId).toList(), pageable);
        return attempts.map(attempt -> {
            Exam exam = examsById.get(attempt.getExamId());
            if (exam == null) {
                throw new IllegalStateException("Attempt references an exam outside the teacher result set");
            }
            int totalMarks = questionRepository.findByExamId(exam.getId()).stream()
                    .mapToInt(question -> question.getMarks() == null ? 1 : question.getMarks())
                    .sum();
            if (totalMarks == 0 && exam.getTotalMarks() != null) {
                totalMarks = exam.getTotalMarks();
            }
            User student = attempt.getStudentId() == null
                    ? null : userRepository.findById(attempt.getStudentId()).orElse(null);
            int score = attempt.getScore() == null ? 0 : attempt.getScore();
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("attemptId", attempt.getId());
            row.put("examId", exam.getId());
            row.put("examTitle", exam.getTitle());
            row.put("subjectId", exam.getSubjectId());
            row.put("subjectName", subjectNames.getOrDefault(exam.getSubjectId(), "Unknown subject"));
            row.put("studentId", attempt.getStudentId());
            row.put("studentName", student != null && student.getFullName() != null
                    ? student.getFullName() : "Student " + attempt.getStudentId());
            row.put("score", score);
            row.put("totalMarks", totalMarks);
            row.put("percentage", totalMarks > 0 ? Math.round(score * 10000.0 / totalMarks) / 100.0 : 0);
            row.put("status", attempt.getStatus());
            row.put("completedAt", attempt.getCompletedAt());
            return row;
        });
    }
}
