package com.learnova;

import com.learnova.exception.ResourceNotFoundException;
import com.learnova.model.ProgressTracking;
import com.learnova.model.Subject;
import com.learnova.model.Topic;
import com.learnova.model.TopicCompletion;
import com.learnova.repository.ExamAttemptRepository;
import com.learnova.repository.EnrollmentRepository;
import com.learnova.model.Enrollment;
import org.springframework.security.access.AccessDeniedException;
import com.learnova.repository.ProgressTrackingRepository;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.TopicRepository;
import com.learnova.repository.TopicCompletionRepository;
import com.learnova.service.ProgressService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProgressServiceUnitTest {
    @Mock private ProgressTrackingRepository progressRepository;
    @Mock private SubjectRepository subjectRepository;
    @Mock private TopicRepository topicRepository;
    @Mock private ExamAttemptRepository attemptRepository;
    @Mock private TopicCompletionRepository completionRepository;
    @Mock private EnrollmentRepository enrollmentRepository;
    @InjectMocks private ProgressService progressService;

    @Test
    void updateProgressClampsRequestedCompletionToActualTopicCount() {
        when(completionRepository.lockStudent(34L)).thenReturn(Optional.of(34L));
        when(subjectRepository.findById(12L)).thenReturn(Optional.of(Subject.builder().id(12L).build()));
        when(topicRepository.findBySubjectId(12L)).thenReturn(List.of(
                topic(1L, 12L), topic(2L, 12L), topic(3L, 12L)));
        when(progressRepository.findByStudentIdAndSubjectId(34L, 12L)).thenReturn(Optional.empty());
        when(progressRepository.save(any(ProgressTracking.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProgressTracking negative = progressService.updateProgress(34L, 12L, -2);
        ProgressTracking overLimit = progressService.updateProgress(34L, 12L, 9);
        assertEquals(0, negative.getTopicsCompleted());
        assertEquals(0.0, negative.getCompletionPercentage());
        assertEquals(3, overLimit.getTopicsCompleted());
        assertEquals(100.0, overLimit.getCompletionPercentage());
        assertNull(overLimit.getLastStudiedAt());
    }

    @Test
    void readProgressIncludesNewSubjectsAndZeroTopicSubjectsWithoutDatabaseWrites() {
        when(subjectRepository.findAll()).thenReturn(List.of(
                Subject.builder().id(1L).build(), Subject.builder().id(2L).build()));
        when(topicRepository.findBySubjectId(1L)).thenReturn(List.of());
        when(topicRepository.findBySubjectId(2L)).thenReturn(List.of(topic(4L, 2L), topic(5L, 2L)));
        List<ProgressTracking> progress = progressService.getStudentProgress(34L);
        assertEquals(2, progress.size());
        assertEquals(0, progress.get(0).getTotalTopics());
        assertEquals(2, progress.get(1).getTotalTopics());
        assertNull(progress.get(0).getLastStudiedAt());
        verify(progressRepository, never()).save(any());
    }

    @Test
    void completionIsIdempotentAndOnlyDistinctTopicsIncrement() {
        Topic first = topic(1L, 12L);
        Topic second = topic(2L, 12L);
        List<TopicCompletion> completedTopics = new ArrayList<>();
        ProgressTracking tracking = ProgressTracking.builder().studentId(34L).subjectId(12L).build();
        when(completionRepository.lockStudent(34L)).thenReturn(Optional.of(34L));
        when(topicRepository.findById(1L)).thenReturn(Optional.of(first));
        when(subjectRepository.findById(12L)).thenReturn(Optional.of(Subject.builder().id(12L).build()));
        when(topicRepository.findById(2L)).thenReturn(Optional.of(second));
        when(topicRepository.findBySubjectId(12L)).thenReturn(List.of(first, second));
        when(progressRepository.findByStudentIdAndSubjectId(34L, 12L)).thenReturn(Optional.of(tracking));
        when(completionRepository.findByStudentId(34L)).thenReturn(completedTopics);
        when(completionRepository.findByStudentIdAndTopicId(eq(34L), anyLong()))
                .thenAnswer(invocation -> completedTopics.stream().filter(c -> c.getTopicId().equals(invocation.getArgument(1))).findFirst());
        when(completionRepository.saveAndFlush(any(TopicCompletion.class))).thenAnswer(invocation -> {
            TopicCompletion completion = invocation.getArgument(0);
            completedTopics.add(completion);
            return completion;
        });
        when(progressRepository.save(tracking)).thenReturn(tracking);

        assertEquals(1, progressService.markTopicComplete(34L, 12L, 1L).getTopicsCompleted());
        LocalDateTime firstCompletion = tracking.getLastStudiedAt();
        assertEquals(1, progressService.markTopicComplete(34L, 12L, 1L).getTopicsCompleted());
        assertEquals(firstCompletion, tracking.getLastStudiedAt());
        assertEquals(2, progressService.markTopicComplete(34L, 12L, 2L).getTopicsCompleted());
        verify(completionRepository, times(2)).saveAndFlush(any());
    }

    @Test
    void rejectsTopicFromDifferentSubject() {
        when(completionRepository.lockStudent(34L)).thenReturn(Optional.of(34L));
        when(topicRepository.findById(1L)).thenReturn(Optional.of(topic(1L, 99L)));
        assertThrows(ResponseStatusException.class, () -> progressService.markTopicComplete(34L, 12L, 1L));
        verify(completionRepository, never()).saveAndFlush(any());
    }

    @Test
    void rejectsMissingTopic() {
        when(completionRepository.lockStudent(34L)).thenReturn(Optional.of(34L));
        when(topicRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> progressService.markTopicComplete(34L, 12L, 1L));
        verify(completionRepository, never()).saveAndFlush(any());
    }

    @Test
    void overviewUsesRealDistinctCompletionDaysAndPreservesUnattributedLegacyCount() {
        LocalDateTime today = LocalDateTime.now(ZoneOffset.UTC).toLocalDate().atStartOfDay();
        when(completionRepository.findByStudentId(34L)).thenReturn(List.of(
                new TopicCompletion(34L, 1L, today.plusHours(1)),
                new TopicCompletion(34L, 2L, today.plusHours(2)),
                new TopicCompletion(34L, 3L, today.minusDays(1)),
                new TopicCompletion(34L, 4L, today.minusDays(3))));
        when(subjectRepository.findAll()).thenReturn(List.of(Subject.builder().id(12L).build()));
        when(topicRepository.findBySubjectId(12L)).thenReturn(List.of(
                topic(1L, 12L), topic(2L, 12L), topic(3L, 12L), topic(4L, 12L), topic(5L, 12L), topic(6L, 12L)));
        when(progressRepository.findByStudentId(34L)).thenReturn(List.of(
                ProgressTracking.builder().studentId(34L).subjectId(12L).topicsCompleted(5).build()));

        var overview = progressService.getStudentOverview(34L);
        assertEquals(2, overview.get("studyStreakDays"));
        assertEquals(5, overview.get("topicsCompleted"));
        assertEquals(6, overview.get("totalTopics"));
        assertEquals(List.of(1L, 2L, 3L, 4L), overview.get("completedTopicIds"));
    }

    @Test
    void noCompletionDatesMeansNoStreak() {
        assertEquals(0, progressService.getStudentOverview(34L).get("studyStreakDays"));
    }

    @Test
    void classUnrelatedProgressIsNotDisclosedOrWritable() {
        var visible = Subject.builder().id(12L).classId(2L).build();
        var unrelated = Subject.builder().id(99L).classId(3L).build();
        when(enrollmentRepository.findByStudentId(34L)).thenReturn(List.of(Enrollment.builder().studentId(34L).classId(2L).build()));
        when(subjectRepository.findAll()).thenReturn(List.of(visible, unrelated));
        when(topicRepository.findBySubjectId(12L)).thenReturn(List.of(topic(1L,12L)));
        when(completionRepository.findByStudentId(34L)).thenReturn(List.of(new TopicCompletion(34L,1L,LocalDateTime.now()),new TopicCompletion(34L,2L,LocalDateTime.now())));
        var overview=progressService.getStudentOverview(34L);
        assertEquals(List.of(1L),overview.get("completedTopicIds"));
        assertEquals(1,overview.get("subjectsEnrolled"));
        verify(topicRepository,never()).findBySubjectId(99L);
        when(completionRepository.lockStudent(34L)).thenReturn(Optional.of(34L));
        when(topicRepository.findById(2L)).thenReturn(Optional.of(topic(2L,99L)));
        when(subjectRepository.findById(99L)).thenReturn(Optional.of(unrelated));
        assertThrows(AccessDeniedException.class,()->progressService.markTopicComplete(34L,99L,2L));
        assertThrows(AccessDeniedException.class,()->progressService.updateProgress(34L,99L,1));
        verify(completionRepository,never()).saveAndFlush(any());
    }

    private Topic topic(Long id, Long subjectId) {
        return Topic.builder().id(id).subjectId(subjectId).title("Topic " + id).build();
    }
}
