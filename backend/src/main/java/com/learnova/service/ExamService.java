package com.learnova.service;

import com.learnova.model.Exam;
import com.learnova.dto.CreateExamRequest;
import com.learnova.dto.CreateQuestionRequest;
import com.learnova.exception.ResourceNotFoundException;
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
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.core.JsonProcessingException;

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

    /** Create or replace an unpublished assessment atomically, including its reviewed questions. */
    @Transactional
    public Exam createDraft(CreateExamRequest request, Long teacherId) {
        Exam exam = new Exam();
        exam.setCreatedBy(teacherId);
        exam.setStatus("draft");
        return saveDraft(exam, request);
    }

    @Transactional
    public Exam updateDraft(Long id, CreateExamRequest request) {
        Exam exam = examRepository.findByIdForUpdate(id).orElseThrow(ResourceNotFoundException::new);
        if (!"draft".equals(exam.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Only drafts can be edited");
        return saveDraft(exam, request);
    }

    private Exam saveDraft(Exam exam, CreateExamRequest request) {
        if (exam.getId() != null && !Objects.equals(exam.getSubjectId(), request.subjectId()) && request.questions() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Changing subject requires replacing the draft questions");
        }
        exam.setSubjectId(request.subjectId());
        exam.setTitle(request.title());
        exam.setDescription(request.description());
        exam.setDurationMinutes(request.durationMinutes() == null ? 30 : request.durationMinutes());
        exam.setScheduledAt(request.scheduledAt());
        exam.setIsProctored(Boolean.TRUE.equals(request.isProctored()));
        exam.setTotalMarks(0);
        Exam saved = examRepository.saveAndFlush(exam);
        List<CreateQuestionRequest> requestQuestions = request.questions();
        if (requestQuestions != null) {
            List<Question> reviewed = requestQuestions.stream().map(q ->
                    AssessmentQuestionService.nested(q, saved.getId(), null, saved.getSubjectId())).toList();
            questionRepository.deleteForExam(saved.getId());
            questionRepository.saveAllAndFlush(reviewed);
        }
        var items = questionRepository.findByExamId(saved.getId());
        // Avoid reserving misleading marks: derive from the questions, not a separately entered total.
        saved.setTotalMarks(items.stream().mapToInt(q -> q.getMarks() == null ? 1 : q.getMarks()).sum());
        if (Boolean.TRUE.equals(request.publish())) applyPublish(saved, items);
        return examRepository.save(saved);
    }

    @Transactional
    public Exam publish(Long id) {
        Exam exam = examRepository.findByIdForUpdate(id).orElseThrow(ResourceNotFoundException::new);
        if ("active".equals(exam.getStatus()) || "scheduled".equals(exam.getStatus())) return exam;
        if (!"draft".equals(exam.getStatus())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Only drafts can be published");
        applyPublish(exam, questionRepository.findByExamId(id));
        return examRepository.save(exam);
    }

    @Transactional
    public Exam close(Long id) {
        Exam exam = examRepository.findByIdForUpdate(id).orElseThrow(ResourceNotFoundException::new);
        if ("completed".equals(exam.getStatus())) return exam;
        if (!"active".equals(exam.getStatus()) && !"scheduled".equals(exam.getStatus())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only published exams can be closed");
        }
        exam.setStatus("completed");
        // Existing attempts may still resume or submit until their original server-owned deadline.
        return examRepository.save(exam);
    }

    private void applyPublish(Exam exam, List<Question> items) {
        exam.setTotalMarks(AssessmentQuestionService.validateAndTotal(items));
        exam.setStatus(exam.getScheduledAt() != null && exam.getScheduledAt().isAfter(LocalDateTime.now(java.time.ZoneOffset.UTC)) ? "scheduled" : "active");
    }

    public Page<Exam> findTeacherVisible(Long teacher, Long subject, Pageable pageable) {
        return examRepository.findTeacherVisible(teacher, subject, pageable);
    }

    public Page<Exam> findStudentVisible(Long student, Long subject, Pageable pageable) {
        return examRepository.findStudentVisible(student, subject, pageable);
    }

    public void requireActiveAttemptForQuestions(Long examId, Long studentId) {
        var attempt = attemptRepository.findFirstByExamIdAndStudentIdOrderByIdDesc(examId, studentId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Start the exam before reading its questions"));
        if (!"in_progress".equals(attempt.getStatus()) || attempt.getDeadlineAt() == null
                || !LocalDateTime.now().isBefore(attempt.getDeadlineAt())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Exam attempt is no longer active");
        }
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

    public Page<Map<String, Object>> getStaffQuestionsForExam(Long examId, Pageable pageable) {
        return questionRepository.findByExamId(examId, pageable).map(q -> {
            var item = questionResponse(q);
            item.put("correctOption", q.getCorrectOption());
            return item;
        });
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

    @Transactional
    public ExamAttempt startAttempt(Long examId, Long studentId) {
        // Serialize creation per exam so racing requests cannot reset the timer or mint another attempt.
        Exam exam = examRepository.findByIdForUpdate(examId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        var existing = attemptRepository.findFirstByExamIdAndStudentIdOrderByIdDesc(examId, studentId);
        if (existing.isPresent()) {
            ExamAttempt previous = attemptRepository.findByIdForUpdate(existing.get().getId()).orElseThrow();
            if ("in_progress".equals(previous.getStatus())) {
                ensureDeadline(previous, exam);
                expireIfDue(previous);
                attemptRepository.save(previous);
            }
            previous.setProctored(exam.getIsProctored());
            return previous;
        }
        LocalDateTime now = LocalDateTime.now();
        if (!("active".equals(exam.getStatus()) || "scheduled".equals(exam.getStatus()))
                || (exam.getScheduledAt() != null && exam.getScheduledAt().isAfter(LocalDateTime.now(java.time.ZoneOffset.UTC)))
                || ("scheduled".equals(exam.getStatus()) && exam.getScheduledAt() == null)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Exam is not open");
        }
        if (questionRepository.findByExamId(examId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Exam has no questions");
        }
        ExamAttempt attempt = ExamAttempt.builder()
                .examId(examId)
                .studentId(studentId)
                .score(0)
                .status("in_progress")
                .startedAt(now)
                .build();
        ensureDeadline(attempt, exam);
        attempt.setProctored(exam.getIsProctored());
        return attemptRepository.save(attempt);
    }

    private void ensureDeadline(ExamAttempt attempt, Exam exam) {
        if (attempt.getDeadlineAt() == null) {
            int minutes = exam.getDurationMinutes() != null && exam.getDurationMinutes() > 0 ? exam.getDurationMinutes() : 30;
            attempt.setDeadlineAt(attempt.getStartedAt().plusMinutes(minutes));
        }
    }

    private boolean expireIfDue(ExamAttempt attempt) {
        if ("in_progress".equals(attempt.getStatus()) && attempt.getDeadlineAt() != null &&
                !LocalDateTime.now().isBefore(attempt.getDeadlineAt())) {
            attempt.setStatus("expired");
            attempt.setScore(0);
            attempt.setTerminationReason("Exam deadline expired before submission");
            attempt.setCompletedAt(attempt.getDeadlineAt());
            return true;
        }
        return false;
    }

    private static final ObjectMapper REVIEW_MAPPER = new ObjectMapper();

    @Transactional
    public Optional<Map<String, Object>> submitAttempt(Long attemptId, Map<String, String> answers) {
        Optional<ExamAttempt> attemptOpt = attemptRepository.findByIdForUpdate(attemptId);
        if (attemptOpt.isEmpty()) {
            return Optional.empty();
        }

        ExamAttempt attempt = attemptOpt.get();
        if (!"in_progress".equals(attempt.getStatus())) {
            return resultForAttempt(attempt);
        }
        Exam exam = examRepository.findById(attempt.getExamId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        ensureDeadline(attempt, exam);
        if (expireIfDue(attempt)) {
            attemptRepository.save(attempt);
            return resultForAttempt(attempt);
        }

        List<Question> questions = questionRepository.findByExamId(attempt.getExamId());
        int totalScore = 0;
        List<Map<String, Object>> reviewList = new ArrayList<>();

        for (Question q : questions) {
            int qMarks = q.getMarks() != null ? q.getMarks() : 1;

            String studentAns = answers != null ? answers.get(String.valueOf(q.getId())) : null;
            if (studentAns != null) {
                studentAns = studentAns.trim().toUpperCase(Locale.ROOT);
                if (!Set.of("A", "B", "C", "D").contains(studentAns)) studentAns = null;
            }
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

        try {
            attempt.setReviewJson(REVIEW_MAPPER.writeValueAsString(reviewList));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot save answer review", e);
        }
        attempt.setScore(totalScore);
        attempt.setStatus("completed");
        attempt.setCompletedAt(LocalDateTime.now());
        attemptRepository.save(attempt);

        return Optional.of(buildResult(attempt, exam, questions, reviewList));
    }

    public Optional<Map<String, Object>> getAttemptResult(Long attemptId) {
        Optional<ExamAttempt> attemptOpt = attemptRepository.findById(attemptId);
        if (attemptOpt.isEmpty()) {
            return Optional.empty();
        }

        return resultForAttempt(attemptOpt.get());
    }

    private Optional<Map<String, Object>> resultForAttempt(ExamAttempt attempt) {
        Exam exam = examRepository.findById(attempt.getExamId()).orElse(null);
        List<Question> questions = questionRepository.findByExamId(attempt.getExamId());
        List<Map<String, Object>> review = null;
        if ("completed".equals(attempt.getStatus()) && attempt.getReviewJson() != null) {
            try {
                review = REVIEW_MAPPER.readValue(attempt.getReviewJson(), new TypeReference<List<Map<String, Object>>>() {});
            } catch (JsonProcessingException e) {
                throw new IllegalStateException("Cannot read saved answer review", e);
            }
        }
        return Optional.of(buildResult(attempt, exam, questions, review));
    }

    private Map<String, Object> buildResult(ExamAttempt attempt, Exam exam, List<Question> questions, List<Map<String, Object>> review) {
        int maxPossible = review == null ? questions.stream().mapToInt(q -> q.getMarks() != null ? q.getMarks() : 1).sum()
                : review.stream().mapToInt(q -> ((Number) q.get("marks")).intValue()).sum();
        int score = attempt.getScore() != null ? attempt.getScore() : 0;
        double pct = maxPossible > 0 ? score * 100.0 / maxPossible : 0;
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
        result.put("questionsCount", review == null ? questions.size() : review.size());
        result.put("proctoringLogs", proctoringLogRepository.findByExamAttemptId(attempt.getId()));
        if (attempt.getStartedAt() != null && attempt.getCompletedAt() != null)
            result.put("timeTakenMinutes", Math.max(0, java.time.Duration.between(attempt.getStartedAt(), attempt.getCompletedAt()).toMinutes()));
        if (review != null) {
            result.put("review", review);
            result.put("reviewItems", review.stream().map(item -> {
                Map<String, Object> row = new HashMap<>(item);
                row.put("correctAnswer", row.remove("correctOption"));
                return row;
            }).toList());
            result.put("correctAnswers", review.stream().filter(item -> Boolean.TRUE.equals(item.get("isCorrect"))).count());
            result.put("wrongAnswers", review.stream().filter(item -> !Boolean.TRUE.equals(item.get("isCorrect"))).count());
        }
        return result;
    }

    public List<ExamAttempt> getStudentAttempts(Long studentId) {
        return attemptRepository.findByStudentId(studentId);
    }

    public Page<ExamAttempt> getStudentAttempts(Long studentId, Pageable pageable) {
        return attemptRepository.findByStudentId(studentId, pageable);
    }

    public List<Map<String, Object>> getTeacherResults(Long teacherId) {
        return getTeacherResults(teacherId, Pageable.unpaged()).getContent();
    }

    public Page<Map<String, Object>> getTeacherResults(Long teacherId, Pageable pageable) {
        List<Exam> exams = examRepository.findTeacherOwnedForResults(teacherId);
        if (exams.isEmpty()) return Page.empty(pageable);

        Map<Long, Exam> examsById = new HashMap<>();
        exams.forEach(exam -> examsById.put(exam.getId(), exam));
        Map<Long, String> subjectNames = new HashMap<>();
        for (Subject subject : subjectRepository.findByTeacherId(teacherId)) {
            subjectNames.put(subject.getId(), subject.getName());
        }
        Page<ExamAttempt> attempts = attemptRepository.findVisibleClosedAttempts(
                exams.stream().map(Exam::getId).toList(), pageable);
        return attempts.map(attempt -> {
            Exam exam = examsById.get(attempt.getExamId());
            if (exam == null) throw new IllegalStateException("Attempt references an exam outside the teacher result set");
            Integer totalMarks = null;
            // Historical result percentages are based on the immutable submitted snapshot only.
            if ("completed".equals(attempt.getStatus()) && attempt.getReviewJson() != null) {
                try {
                    List<Map<String, Object>> review = REVIEW_MAPPER.readValue(attempt.getReviewJson(), new TypeReference<>() {});
                    totalMarks = review.stream().mapToInt(item -> ((Number) item.get("marks")).intValue()).sum();
                } catch (JsonProcessingException | RuntimeException invalid) {
                    // A legacy or invalid snapshot must not result in a fabricated percentage.
                    totalMarks = null;
                }
            }
            User student = attempt.getStudentId() == null ? null : userRepository.findById(attempt.getStudentId()).orElse(null);
            Integer score = "completed".equals(attempt.getStatus()) ? attempt.getScore() : null;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("attemptId", attempt.getId());
            row.put("examId", exam.getId());
            row.put("examTitle", exam.getTitle());
            row.put("subjectId", exam.getSubjectId());
            row.put("subjectName", subjectNames.getOrDefault(exam.getSubjectId(), "Standalone exam"));
            row.put("studentId", attempt.getStudentId());
            row.put("studentName", student != null && student.getFullName() != null ? student.getFullName() : "Student " + attempt.getStudentId());
            row.put("score", score);
            row.put("totalMarks", totalMarks);
            row.put("percentage", totalMarks != null && totalMarks > 0 && score != null ? Math.round(score * 10000.0 / totalMarks) / 100.0 : null);
            row.put("status", attempt.getStatus());
            row.put("completedAt", attempt.getCompletedAt());
            return row;
        });
    }
}
