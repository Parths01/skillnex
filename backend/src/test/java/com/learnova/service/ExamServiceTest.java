package com.learnova.service;

import com.learnova.model.Exam;
import com.learnova.model.ExamAttempt;
import com.learnova.model.ProctoringLog;
import com.learnova.model.Question;
import com.learnova.model.Subject;
import com.learnova.repository.ExamAttemptRepository;
import com.learnova.repository.ExamRepository;
import com.learnova.repository.ProctoringLogRepository;
import com.learnova.repository.QuestionRepository;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ExamServiceTest {

    @Mock
    private ExamRepository examRepository;
    @Mock
    private ExamAttemptRepository attemptRepository;
    @Mock
    private QuestionRepository questionRepository;
    @Mock
    private ProctoringLogRepository proctoringLogRepository;
    @Mock
    private SubjectRepository subjectRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private ExamService examService;

    @Test
    void appliesDefaultStatusAndDelegatesExamLookups() {
        Exam exam = Exam.builder().id(1L).title("Midterm").build();
        exam.setStatus(null);
        when(examRepository.save(exam)).thenReturn(exam);
        when(examRepository.findById(1L)).thenReturn(Optional.of(exam));
        when(examRepository.findAll()).thenReturn(List.of(exam));

        assertEquals("active", examService.create(exam).getStatus());
        assertEquals(Optional.of(exam), examService.getById(1L));
        assertEquals(List.of(exam), examService.getAll());
        examService.getBySubjectId(3L);
        examService.getAll(PageRequest.of(0, 10));
        examService.getBySubjectId(3L, PageRequest.of(0, 10));
        verify(examRepository).findBySubjectId(3L);
    }

    @Test
    void questionResponsesNeverExposeCorrectAnswersAndSupportPaging() {
        Question question = question(1L, 4L, "B", 2);
        when(questionRepository.findByExamId(4L)).thenReturn(List.of(question));
        when(questionRepository.findByExamId(4L, PageRequest.of(0, 5)))
                .thenReturn(new PageImpl<>(List.of(question)));

        Map<String, Object> response = examService.getQuestionsForExam(4L).get(0);
        Page<Map<String, Object>> page = examService.getQuestionsForExam(4L, PageRequest.of(0, 5));

        assertEquals("Question 1", response.get("questionText"));
        assertEquals(2, response.get("marks"));
        assertFalse(response.containsKey("correctOption"));
        assertFalse(page.getContent().get(0).containsKey("correctOption"));
    }

    @Test
    void startsAndScoresAttemptIncludingReviewAndProctoringLogs() {
        ExamAttempt attempt = ExamAttempt.builder().id(8L).examId(4L).studentId(3L).build();
        when(attemptRepository.save(any(ExamAttempt.class))).thenAnswer(invocation -> {
            ExamAttempt saved = invocation.getArgument(0);
            saved.setId(8L);
            return saved;
        });
        Exam exam = Exam.builder().id(4L).title("Midterm").totalMarks(20).status("active").durationMinutes(30).build();
        when(examRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(exam));
        when(attemptRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(attempt));
        when(questionRepository.findByExamId(4L)).thenReturn(List.of(
                question(1L, 4L, "A", 2), question(2L, 4L, "B", 3)));
        when(examRepository.findById(4L)).thenReturn(Optional.of(exam));
        List<ProctoringLog> logs = List.of(ProctoringLog.builder().examAttemptId(8L).build());
        when(proctoringLogRepository.findByExamAttemptId(8L)).thenReturn(logs);

        ExamAttempt started = examService.startAttempt(4L, 3L);
        Map<String, Object> result = examService.submitAttempt(8L, Map.of("1", " a ", "2", "D")).orElseThrow();

        assertEquals("in_progress", started.getStatus());
        assertEquals(3L, started.getStudentId());
        assertEquals(2, result.get("score"));
        assertEquals(5, result.get("totalMarks"));
        assertEquals(40.0, result.get("percentage"));
        assertEquals(1L, result.get("correctAnswers"));
        assertEquals(1L, result.get("wrongAnswers"));
        assertEquals(logs, result.get("proctoringLogs"));
        assertEquals("A", ((Map<?, ?>) ((List<?>) result.get("review")).get(0)).get("correctOption"));
        assertEquals("A", ((Map<?, ?>) ((List<?>) result.get("reviewItems")).get(0)).get("correctAnswer"));
    }

    @Test
    void returnsEmptyForMissingAttemptsAndReusesCompletedResults() {
        when(attemptRepository.findById(99L)).thenReturn(Optional.empty());
        when(attemptRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());
        assertEquals(Optional.empty(), examService.submitAttempt(99L, Map.of()));
        assertEquals(Optional.empty(), examService.getAttemptResult(99L));

        ExamAttempt completed = ExamAttempt.builder().id(8L).examId(4L).studentId(3L)
                .score(2).status("completed").build();
        when(attemptRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(completed));
        when(examRepository.findById(4L)).thenReturn(Optional.empty());
        when(questionRepository.findByExamId(4L)).thenReturn(List.of(question(1L, 4L, "A", 2)));
        when(proctoringLogRepository.findByExamAttemptId(8L)).thenReturn(List.of());

        Map<String, Object> result = examService.submitAttempt(8L, Map.of()).orElseThrow();

        assertEquals("Exam", result.get("examTitle"));
        assertEquals(1, result.get("questionsCount"));
        assertEquals(100.0, result.get("percentage"));
        verify(attemptRepository, never()).save(completed);
    }

    @Test
    void pagesTeacherResultsAndReturnsAnEmptyPageWhenTeacherHasNoExams() {
        PageRequest pageable = PageRequest.of(0, 10);
        when(examRepository.findTeacherOwnedForResults(7L)).thenReturn(List.of());
        assertTrue(examService.getTeacherResults(7L, pageable).isEmpty());

        Exam exam = Exam.builder().id(4L).subjectId(6L).title("Midterm").createdBy(7L).totalMarks(10).build();
        ExamAttempt attempt = ExamAttempt.builder().id(8L).examId(4L).studentId(3L).score(4).status("completed").build();
        when(examRepository.findTeacherOwnedForResults(7L)).thenReturn(List.of(exam));
        when(subjectRepository.findByTeacherId(7L)).thenReturn(List.of(
                Subject.builder().id(6L).name("Math").build()));
        when(attemptRepository.findVisibleClosedAttempts(List.of(4L), pageable)).thenReturn(new PageImpl<>(List.of(attempt)));
        attempt.setReviewJson("[{\"marks\":5}]");
        when(userRepository.findById(3L)).thenReturn(Optional.empty());

        Map<String, Object> result = examService.getTeacherResults(7L, pageable).getContent().get(0);

        assertEquals("Math", result.get("subjectName"));
        assertEquals("Student 3", result.get("studentName"));
        assertEquals(80.0, result.get("percentage"));
    }

    @Test
    void rejectsPagedTeacherRowsOutsideTheirExamSet() {
        PageRequest pageable = PageRequest.of(0, 10);
        Exam exam = Exam.builder().id(4L).createdBy(7L).build();
        ExamAttempt attempt = ExamAttempt.builder().id(8L).examId(9L).build();
        when(examRepository.findTeacherOwnedForResults(7L)).thenReturn(List.of(exam));
        when(subjectRepository.findByTeacherId(7L)).thenReturn(List.of());
        when(attemptRepository.findVisibleClosedAttempts(List.of(4L), pageable)).thenReturn(new PageImpl<>(List.of(attempt)));

        assertThrows(IllegalStateException.class, () -> examService.getTeacherResults(7L, pageable));
    }

    @Test
    void blocksFutureExamStarts() {
        Exam e = Exam.builder().id(4L).status("scheduled")
                .scheduledAt(java.time.LocalDateTime.now().plusHours(1)).build();
        when(examRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(e));
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> examService.startAttempt(4L, 3L));
        verify(attemptRepository, never()).save(any());
    }

    @Test
    void resumesExistingAttemptWithoutExtendingDeadline() {
        Exam e = Exam.builder().id(4L).status("active").durationMinutes(30).build();
        ExamAttempt a = ExamAttempt.builder().id(8L).examId(4L).studentId(3L)
                .startedAt(java.time.LocalDateTime.now().minusMinutes(5)).build();
        a.setDeadlineAt(a.getStartedAt().plusMinutes(30));
        when(examRepository.findByIdForUpdate(4L)).thenReturn(Optional.of(e));
        when(attemptRepository.findFirstByExamIdAndStudentIdOrderByIdDesc(4L, 3L)).thenReturn(Optional.of(a));
        when(attemptRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(a));
        ExamAttempt result = examService.startAttempt(4L, 3L);
        assertEquals(8L, result.getId());
        assertEquals(a.getStartedAt().plusMinutes(30), result.getDeadlineAt());
        assertTrue(result.getRemainingSeconds() < 25 * 60);
    }

    @Test
    void doesNotGradeTerminatedOrExpiredAnswers() {
        Exam e = Exam.builder().id(4L).status("active").durationMinutes(30).build();
        ExamAttempt terminated = ExamAttempt.builder().id(8L).examId(4L).studentId(3L).status("terminated").score(0).build();
        ExamAttempt late = ExamAttempt.builder().id(9L).examId(4L).studentId(3L)
                .startedAt(java.time.LocalDateTime.now().minusHours(1)).score(0).build();
        when(attemptRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(terminated));
        when(attemptRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(late));
        when(examRepository.findById(4L)).thenReturn(Optional.of(e));
        when(questionRepository.findByExamId(4L)).thenReturn(List.of(question(1L, 4L, "A", 2)));
        Map<String, Object> terminatedResult = examService.submitAttempt(8L, Map.of("1", "A")).orElseThrow();
        Map<String, Object> lateResult = examService.submitAttempt(9L, Map.of("1", "A")).orElseThrow();
        assertEquals("terminated", terminatedResult.get("status"));
        assertEquals("expired", lateResult.get("status"));
        assertEquals(0, terminatedResult.get("score"));
        assertEquals(0, lateResult.get("score"));
        assertFalse(terminatedResult.containsKey("review"));
        assertFalse(lateResult.containsKey("review"));
        verify(attemptRepository, never()).save(terminated);
        verify(attemptRepository).save(late);
    }

    private Question question(Long id, Long examId, String correctOption, Integer marks) {
        return Question.builder().id(id).examId(examId).questionText("Question " + id)
                .optionA("A").optionB("B").optionC("C").optionD("D")
                .correctOption(correctOption).marks(marks).build();
    }
}
