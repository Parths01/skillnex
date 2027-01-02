package com.learnova.service;

import com.learnova.dto.ProctoringLogRequest;
import com.learnova.model.ExamAttempt;
import com.learnova.model.ProctoringLog;
import com.learnova.repository.ExamAttemptRepository;
import com.learnova.repository.ProctoringLogRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProctoringServiceTest {

    @Mock
    private ProctoringLogRepository proctoringLogRepository;
    @Mock
    private ExamAttemptRepository examAttemptRepository;
    @InjectMocks
    private ProctoringService proctoringService;

    @Test
    void persistsViolationWithDefaultWarningCount() {
        when(proctoringLogRepository.save(any(ProctoringLog.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProctoringLog saved = proctoringService.logViolation(
                new ProctoringLogRequest(12L, 7L, "tab_switch", "Left exam", null, null));

        assertEquals(12L, saved.getExamAttemptId());
        assertEquals(7L, saved.getStudentId());
        assertEquals(1, saved.getWarningCount());
        assertEquals("tab_switch", saved.getViolationType());
        verify(proctoringLogRepository).save(saved);
    }

    @Test
    void terminatesExistingAttemptButDoesNothingForUnknownAttempt() {
        ExamAttempt attempt = ExamAttempt.builder().id(12L).status("in_progress").build();
        when(examAttemptRepository.findByIdForUpdate(12L)).thenReturn(Optional.of(attempt));
        when(examAttemptRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        proctoringService.terminateExam(12L, "Too many warnings");
        proctoringService.terminateExam(99L, "Missing");

        assertEquals("terminated", attempt.getStatus());
        assertEquals("Too many warnings", attempt.getTerminationReason());
        verify(examAttemptRepository).save(attempt);
        verify(examAttemptRepository, never()).save(null);
    }

    @Test
    void getsLogsForAttempt() {
        List<ProctoringLog> logs = List.of(ProctoringLog.builder().examAttemptId(12L).build());
        when(proctoringLogRepository.findByExamAttemptId(12L)).thenReturn(logs);

        assertEquals(logs, proctoringService.getLogsForAttempt(12L));
    }
}
