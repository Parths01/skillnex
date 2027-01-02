package com.learnova.service;

import com.learnova.dto.CreateQuestionRequest;
import com.learnova.model.Question;
import com.learnova.repository.ExamRepository;
import com.learnova.repository.QuizRepository;
import com.learnova.repository.TopicRepository;
import com.learnova.repository.QuestionRepository;
import com.learnova.exception.ResourceNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Objects;

@Service
public class AssessmentQuestionService {
    private static final int MAX_QUESTIONS = 100;
    private final QuestionRepository questions;
    private final ExamRepository exams;
    private final QuizRepository quizzes;
    private final TopicRepository topics;

    public AssessmentQuestionService(QuestionRepository questions, ExamRepository exams,
            QuizRepository quizzes, TopicRepository topics) {
        this.questions = questions;
        this.exams = exams;
        this.quizzes = quizzes;
        this.topics = topics;
    }

    @Transactional
    public Question create(CreateQuestionRequest request) {
        if (request.examId() != null && request.quizId() != null) throw bad("Choose a single assessment");
        Long subject = lockDraftAndResolveSubject(request.examId(), request.quizId(), request.subjectId(), true);
        if (subject == null && request.examId() == null && request.quizId() == null) throw bad("Choose a subject");
        Question question = build(request, request.examId(), request.quizId(), subject);
        applyPracticeMetadata(question, request);
        return questions.save(question);
    }

    @Transactional
    public Question update(Long id, CreateQuestionRequest request) {
        Question existing = questions.findById(id).orElseThrow(ResourceNotFoundException::new);
        lockDraftAndResolveSubject(existing.getExamId(), existing.getQuizId(), existing.getSubjectId(), false);
        if ((request.examId() != null && !Objects.equals(request.examId(), existing.getExamId()))
                || (request.quizId() != null && !Objects.equals(request.quizId(), existing.getQuizId()))
                || (request.subjectId() != null && !Objects.equals(request.subjectId(), existing.getSubjectId()))) {
            throw bad("A question cannot change its assessment or subject");
        }
        applyContent(existing, request);
        applyPracticeMetadata(existing, request);
        return questions.save(existing);
    }

    @Transactional
    public void delete(Long id) {
        Question existing = questions.findById(id).orElseThrow(ResourceNotFoundException::new);
        lockDraftAndResolveSubject(existing.getExamId(), existing.getQuizId(), existing.getSubjectId(), false);
        questions.delete(existing);
    }

    private Long lockDraftAndResolveSubject(Long examId, Long quizId, Long subjectId, boolean creating) {
        Long inherited = subjectId;
        if (examId != null) {
            var exam = exams.findByIdForUpdate(examId).orElseThrow(ResourceNotFoundException::new);
            if (!"draft".equals(exam.getStatus())) throw conflict();
            inherited = exam.getSubjectId();
            if (creating && questions.countByExamId(examId) >= MAX_QUESTIONS) throw bad("At most 100 questions");
        } else if (quizId != null) {
            var quiz = quizzes.findByIdForUpdate(quizId).orElseThrow(ResourceNotFoundException::new);
            if (Boolean.TRUE.equals(quiz.getIsActive())) throw conflict();
            inherited = topics.findById(quiz.getTopicId()).orElseThrow(ResourceNotFoundException::new).getSubjectId();
            if (creating && questions.countByQuizId(quizId) >= MAX_QUESTIONS) throw bad("At most 100 questions");
        }
        if ((examId != null || quizId != null) && subjectId != null && !Objects.equals(subjectId, inherited)) {
            throw bad("Question subject must match its assessment");
        }
        return inherited;
    }

    public static Question build(CreateQuestionRequest request, Long examId, Long quizId, Long subjectId) {
        Question question = new Question();
        question.setExamId(examId);
        question.setQuizId(quizId);
        question.setSubjectId(subjectId);
        applyContent(question, request);
        return question;
    }

    public static Question nested(CreateQuestionRequest request, Long examId, Long quizId, Long subjectId) {
        if (request == null || request.examId() != null || request.quizId() != null || request.subjectId() != null
                || request.practiceTopicId() != null || request.practiceDifficulty() != null) {
            throw bad("Embedded questions cannot reference another assessment or standalone practice tags");
        }
        return build(request, examId, quizId, subjectId);
    }

    /** Optional, teacher-assigned tags describe standalone practice-bank items only. */
    private void applyPracticeMetadata(Question question, CreateQuestionRequest request) {
        if (question.getExamId() != null || question.getQuizId() != null) {
            if (request.practiceTopicId() != null || request.practiceDifficulty() != null) {
                throw bad("Practice tags are only supported for standalone practice questions");
            }
            return;
        }
        if (request.practiceTopicId() != null && topics.findById(request.practiceTopicId())
                .filter(t -> Objects.equals(t.getSubjectId(), question.getSubjectId())).isEmpty()) {
            throw bad("Practice topic must belong to the question subject");
        }
        if (request.practiceDifficulty() != null && !List.of("easy", "medium", "hard").contains(request.practiceDifficulty())) {
            throw bad("Choose easy, medium or hard difficulty");
        }
        question.setPracticeTopicId(request.practiceTopicId());
        question.setPracticeDifficulty(request.practiceDifficulty());
    }

    public static int validateAndTotal(List<Question> items) {
        if (items.isEmpty() || items.size() > MAX_QUESTIONS) throw bad("Publish requires 1–100 valid questions");
        int total = 0;
        for (var question : items) {
            validate(question);
            total += question.getMarks() == null ? 1 : question.getMarks();
        }
        return total;
    }

    private static void applyContent(Question q, CreateQuestionRequest request) {
        q.setQuestionText(request.questionText());
        q.setOptionA(request.optionA());
        q.setOptionB(request.optionB());
        q.setOptionC(request.optionC());
        q.setOptionD(request.optionD());
        q.setCorrectOption(request.correctOption() == null ? null : request.correctOption().toUpperCase(java.util.Locale.ROOT));
        q.setMarks(request.marks() == null ? 1 : request.marks());
        validate(q);
    }

    private static void validate(Question q) {
        if (q.getQuestionText() == null || q.getQuestionText().isBlank() || q.getOptionA() == null || q.getOptionA().isBlank()
                || q.getOptionB() == null || q.getOptionB().isBlank() || q.getCorrectOption() == null
                || q.getMarks() == null || q.getMarks() < 1 || q.getMarks() > 1000) throw bad("Invalid question");
        String correct = switch (q.getCorrectOption().toUpperCase(java.util.Locale.ROOT)) {
            case "A" -> q.getOptionA();
            case "B" -> q.getOptionB();
            case "C" -> q.getOptionC();
            case "D" -> q.getOptionD();
            default -> null;
        };
        if (correct == null || correct.isBlank()) throw bad("The correct option must be a non-empty choice");
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
    private static ResponseStatusException conflict() {
        return new ResponseStatusException(HttpStatus.CONFLICT, "Published assessments cannot be edited");
    }
}
