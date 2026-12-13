package com.learnova;

import com.learnova.model.ProgressTracking;
import com.learnova.model.Subject;
import com.learnova.model.Topic;
import com.learnova.repository.ExamAttemptRepository;
import com.learnova.repository.ProgressTrackingRepository;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.TopicRepository;
import com.learnova.service.ProgressService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProgressServiceUnitTest {

    @Mock
    private ProgressTrackingRepository progressRepository;
    @Mock
    private SubjectRepository subjectRepository;
    @Mock
    private TopicRepository topicRepository;
    @Mock
    private ExamAttemptRepository attemptRepository;
    @InjectMocks
    private ProgressService progressService;

    @Test
    void updateProgressClampsRequestedCompletionToValidRange() {
        when(topicRepository.findBySubjectId(12L))
                .thenReturn(List.of(new Topic(), new Topic(), new Topic()));
        when(progressRepository.findByStudentIdAndSubjectId(34L, 12L))
                .thenReturn(Optional.empty());
        when(progressRepository.save(any(ProgressTracking.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProgressTracking negative = progressService.updateProgress(34L, 12L, -2);
        ProgressTracking overLimit = progressService.updateProgress(34L, 12L, 9);

        assertEquals(0, negative.getTopicsCompleted());
        assertEquals(0.0, negative.getCompletionPercentage());
        assertEquals(3, overLimit.getTopicsCompleted());
        assertEquals(100.0, overLimit.getCompletionPercentage());
    }

    @Test
    void initializesProgressForAvailableSubjectsAndUsesOneAsMinimumTopicCount() {
        when(progressRepository.findByStudentId(34L)).thenReturn(new java.util.ArrayList<>());
        when(subjectRepository.findAll()).thenReturn(List.of(
                Subject.builder().id(1L).build(), Subject.builder().id(2L).build()));
        when(topicRepository.findBySubjectId(1L)).thenReturn(List.of());
        when(topicRepository.findBySubjectId(2L)).thenReturn(List.of(new Topic(), new Topic()));
        when(progressRepository.save(any(ProgressTracking.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        List<ProgressTracking> progress = progressService.getStudentProgress(34L);

        assertEquals(2, progress.size());
        assertEquals(1, progress.get(0).getTotalTopics());
        assertEquals(2, progress.get(1).getTotalTopics());
        verify(progressRepository, org.mockito.Mockito.times(2)).save(any(ProgressTracking.class));
    }

    @Test
    void reusesExistingProgressAndUsesFallbackTopicCountWhenUpdating() {
        ProgressTracking existing = ProgressTracking.builder().studentId(34L).subjectId(12L)
                .topicsCompleted(1).totalTopics(2).build();
        when(topicRepository.findBySubjectId(12L)).thenReturn(List.of());
        when(progressRepository.findByStudentIdAndSubjectId(34L, 12L)).thenReturn(Optional.of(existing));
        when(progressRepository.save(existing)).thenReturn(existing);

        ProgressTracking updated = progressService.updateProgress(34L, 12L, 2);

        assertEquals(2, updated.getTopicsCompleted());
        assertEquals(5, updated.getTotalTopics());
        assertEquals(40.0, updated.getCompletionPercentage());
    }

    @Test
    void marksTopicCompleteForExistingProgressAndCapsAtTheTotal() {
        ProgressTracking existing = ProgressTracking.builder().studentId(34L).subjectId(12L)
                .topicsCompleted(2).totalTopics(2).build();
        when(progressRepository.findByStudentIdAndSubjectId(34L, 12L)).thenReturn(Optional.of(existing));
        when(topicRepository.findBySubjectId(12L)).thenReturn(List.of(new Topic(), new Topic()));
        when(progressRepository.save(any(ProgressTracking.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProgressTracking completed = progressService.markTopicComplete(34L, 12L);

        assertEquals(2, completed.getTopicsCompleted());
        assertEquals(100.0, completed.getCompletionPercentage());
    }

    @Test
    void calculatesOverviewFromExistingProgressAndAttemptCount() {
        List<ProgressTracking> progress = List.of(
                ProgressTracking.builder().studentId(34L).subjectId(1L).topicsCompleted(1).totalTopics(2).build(),
                ProgressTracking.builder().studentId(34L).subjectId(2L).topicsCompleted(2).totalTopics(3).build());
        when(progressRepository.findByStudentId(34L)).thenReturn(progress);
        when(attemptRepository.findByStudentId(34L)).thenReturn(List.of(
                new com.learnova.model.ExamAttempt(), new com.learnova.model.ExamAttempt()));

        java.util.Map<String, Object> overview = progressService.getStudentOverview(34L);

        assertEquals(2, overview.get("subjectsEnrolled"));
        assertEquals(3, overview.get("topicsCompleted"));
        assertEquals(5, overview.get("totalTopics"));
        assertEquals(60.0, overview.get("overallProgress"));
        assertEquals(2, overview.get("examsAttempted"));
        assertEquals(9, overview.get("studyStreakDays"));
    }
}
