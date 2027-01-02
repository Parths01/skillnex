package com.learnova.service;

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
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ProgressService {

    private final ProgressTrackingRepository progressRepository;
    private final SubjectRepository subjectRepository;
    private final TopicRepository topicRepository;
    private final ExamAttemptRepository attemptRepository;
    private final TopicCompletionRepository completionRepository;
    private final EnrollmentRepository enrollmentRepository;

    public ProgressService(ProgressTrackingRepository progressRepository,
                           SubjectRepository subjectRepository,
                           TopicRepository topicRepository,
                           ExamAttemptRepository attemptRepository,
                           TopicCompletionRepository completionRepository, EnrollmentRepository enrollmentRepository) {
        this.progressRepository = progressRepository;
        this.subjectRepository = subjectRepository;
        this.topicRepository = topicRepository;
        this.attemptRepository = attemptRepository;
        this.completionRepository = completionRepository;
        this.enrollmentRepository = enrollmentRepository;
    }

    @Transactional(readOnly = true)
    public List<ProgressTracking> getStudentProgress(Long studentId) {
        return summarize(studentId, completionRepository.findByStudentId(studentId)).progress();
    }

    private record ScopedProgress(List<ProgressTracking> progress, List<TopicCompletion> completions) {}

    private ScopedProgress summarize(Long studentId, List<TopicCompletion> completions) {
        Map<Long, ProgressTracking> previous = progressRepository.findByStudentId(studentId).stream()
                .collect(Collectors.toMap(ProgressTracking::getSubjectId, row -> row));
        Set<Long> completed = completions.stream().map(TopicCompletion::getTopicId).collect(Collectors.toSet());
        List<ProgressTracking> result = new ArrayList<>();
        Set<Long> visibleTopics = new HashSet<>();
        Set<Long> enrolledClasses = enrollmentRepository.findByStudentId(studentId).stream().map(Enrollment::getClassId).collect(Collectors.toSet());
        for (Subject subject : subjectRepository.findAll()) {
            if (subject.getClassId() != null && !enrolledClasses.contains(subject.getClassId())) continue;
            List<Topic> topics = topicRepository.findBySubjectId(subject.getId());
            topics.forEach(topic -> visibleTopics.add(topic.getId()));
            ProgressTracking existing = previous.get(subject.getId());
            int known = (int) topics.stream().filter(topic -> completed.contains(topic.getId())).count();
            // Historical stored counts have no known topic identity. Preserve them as a
            // lower bound instead of attributing completions to fabricated topic IDs.
            int count = Math.max(known, existing == null ? 0 : existing.getTopicsCompleted());
            ProgressTracking summary = ProgressTracking.builder()
                    .id(existing == null ? null : existing.getId())
                    .studentId(studentId).subjectId(subject.getId())
                    .lastStudiedAt(existing == null ? null : existing.getLastStudiedAt())
                    .updatedAt(existing == null ? null : existing.getUpdatedAt()).build();
            applyTotals(summary, count, topics.size());
            result.add(summary);
        }
        return new ScopedProgress(result, completions.stream().filter(c -> visibleTopics.contains(c.getTopicId())).toList());
    }

    @Transactional
    public ProgressTracking updateProgress(Long studentId, Long subjectId, int topicsCompleted) {
        lockStudent(studentId);
        requireEligibleSubject(studentId, subjectId);
        List<Topic> topics = topicRepository.findBySubjectId(subjectId);
        Set<Long> completed = completionRepository.findByStudentId(studentId).stream()
                .map(TopicCompletion::getTopicId).collect(Collectors.toSet());
        int known = (int) topics.stream().filter(topic -> completed.contains(topic.getId())).count();
        ProgressTracking tracking = loadTracking(studentId, subjectId);
        applyTotals(tracking, Math.max(known, topicsCompleted), topics.size());
        tracking.setUpdatedAt(LocalDateTime.now(ZoneOffset.UTC));
        // Aggregate administrative corrections are not evidence of study activity.
        return progressRepository.save(tracking);
    }

    @Transactional
    public ProgressTracking markTopicComplete(Long studentId, Long subjectId, Long topicId) {
        lockStudent(studentId);
        Topic topic = topicRepository.findById(topicId).orElseThrow(ResourceNotFoundException::new);
        if (!Objects.equals(topic.getSubjectId(), subjectId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Topic does not belong to subject");
        }
        requireEligibleSubject(studentId, subjectId);
        List<Topic> topics = topicRepository.findBySubjectId(subjectId);
        ProgressTracking tracking = loadTracking(studentId, subjectId);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        if (completionRepository.findByStudentIdAndTopicId(studentId, topicId).isEmpty()) {
            completionRepository.saveAndFlush(new TopicCompletion(studentId, topicId, now));
            tracking.setLastStudiedAt(now);
            tracking.setUpdatedAt(now);
        }
        Set<Long> completed = completionRepository.findByStudentId(studentId).stream()
                .map(TopicCompletion::getTopicId).collect(Collectors.toSet());
        int known = (int) topics.stream().filter(candidate -> completed.contains(candidate.getId())).count();
        applyTotals(tracking, Math.max(known, tracking.getTopicsCompleted()), topics.size());
        return progressRepository.save(tracking);
    }

    private void requireEligibleSubject(Long studentId, Long subjectId) {
        Subject subject = subjectRepository.findById(subjectId).orElseThrow(ResourceNotFoundException::new);
        if (subject.getClassId() != null && !enrollmentRepository.existsByStudentIdAndClassId(studentId, subject.getClassId())) {
            throw new AccessDeniedException("Learner is not enrolled in the subject's class");
        }
    }

    private void lockStudent(Long studentId) {
        completionRepository.lockStudent(studentId).orElseThrow(ResourceNotFoundException::new);
    }

    private ProgressTracking loadTracking(Long studentId, Long subjectId) {
        return progressRepository.findByStudentIdAndSubjectId(studentId, subjectId)
                .orElseGet(() -> ProgressTracking.builder().studentId(studentId).subjectId(subjectId).build());
    }

    private void applyTotals(ProgressTracking tracking, int completed, int total) {
        tracking.setTopicsCompleted(Math.max(0, Math.min(completed, total)));
        tracking.setTotalTopics(total);
        double pct = total > 0 ? (tracking.getTopicsCompleted() * 100.0 / total) : 0.0;
        tracking.setCompletionPercentage(Math.round(pct * 100.0) / 100.0);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getStudentOverview(Long studentId) {
        ScopedProgress scoped = summarize(studentId, completionRepository.findByStudentId(studentId));
        List<TopicCompletion> completions = scoped.completions();
        List<ProgressTracking> progressList = scoped.progress();
        int totalTopicsCompleted = progressList.stream().mapToInt(ProgressTracking::getTopicsCompleted).sum();
        int totalTopicsAll = progressList.stream().mapToInt(ProgressTracking::getTotalTopics).sum();
        double overallPercentage = totalTopicsAll > 0 ? (totalTopicsCompleted * 100.0 / totalTopicsAll) : 0.0;

        Map<String, Object> overview = new HashMap<>();
        overview.put("studentId", studentId);
        overview.put("subjectsEnrolled", progressList.size());
        overview.put("topicsCompleted", totalTopicsCompleted);
        overview.put("totalTopics", totalTopicsAll);
        overview.put("overallProgress", Math.round(overallPercentage * 100.0) / 100.0);
        overview.put("examsAttempted", attemptRepository.findByStudentId(studentId).size());
        overview.put("studyStreakDays", studyStreak(completions, LocalDate.now(ZoneOffset.UTC)));
        overview.put("completedTopicIds", completions.stream().map(TopicCompletion::getTopicId).distinct().toList());
        overview.put("subjectProgress", progressList);
        return overview;
    }

    private int studyStreak(List<TopicCompletion> completions, LocalDate today) {
        Set<LocalDate> days = completions.stream().map(completion -> completion.getCompletedAt().toLocalDate())
                .collect(Collectors.toSet());
        LocalDate day = days.contains(today) ? today : today.minusDays(1);
        int streak = 0;
        while (days.contains(day)) {
            streak++;
            day = day.minusDays(1);
        }
        return streak;
    }
}
