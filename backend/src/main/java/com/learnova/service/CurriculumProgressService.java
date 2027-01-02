package com.learnova.service;

import com.learnova.dto.CurriculumProgressResponse;
import com.learnova.exception.ResourceNotFoundException;
import com.learnova.model.CurriculumProgress;
import com.learnova.repository.CurriculumProgressRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
public class CurriculumProgressService {
    private static final int MAX_ATTEMPTS = 1000;
    private static final int MAX_PRACTICE_QUESTIONS = 32;
    private final CurriculumService curriculum;
    private final CurriculumProgressRepository progress;
    private final ResourceAuthorizationService authorization;

    public CurriculumProgressService(CurriculumService curriculum, CurriculumProgressRepository progress,
                                     ResourceAuthorizationService authorization) {
        this.curriculum = curriculum;
        this.progress = progress;
        this.authorization = authorization;
    }

    @Transactional(readOnly = true)
    public List<CurriculumProgressResponse> list(Authentication authentication) {
        Long studentId = studentId(authentication);
        return progress.findByStudentIdOrderByUpdatedAtDescChapterIdAsc(studentId).stream()
                .map(CurriculumProgressResponse::from).toList();
    }

    @Transactional
    public CurriculumProgressResponse completion(Authentication authentication, String chapterId, boolean completed) {
        Long studentId = studentId(authentication);
        validChapter(chapterId);
        lockStudent(studentId);
        CurriculumProgress record = load(studentId, chapterId);
        record.setCompleted(completed);
        return CurriculumProgressResponse.from(progress.saveAndFlush(record));
    }

    @Transactional
    public CurriculumProgressResponse practice(Authentication authentication, String chapterId, int correct, int total) {
        Long studentId = studentId(authentication);
        var chapter = validChapter(chapterId);
        // The curated chapter provides text-only prompts, not authoritative answer keys.
        // Validate the source question count, and record only a labelled learner self-assessment.
        int expected = chapter.practice().size();
        if (expected < 1 || expected > MAX_PRACTICE_QUESTIONS || total != expected || correct < 0 || correct > total) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Practice result must match the chapter's question count");
        }
        lockStudent(studentId);
        CurriculumProgress record = load(studentId, chapterId);
        if (record.getAttempts() >= MAX_ATTEMPTS) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Practice history has reached its recording limit");
        }
        record.recordPractice(correct, total);
        return CurriculumProgressResponse.from(progress.saveAndFlush(record));
    }

    private CurriculumService.Chapter validChapter(String chapterId) {
        if (chapterId == null || chapterId.length() > 180 || !chapterId.matches("[a-z0-9][a-z0-9-]*")) {
            throw new ResourceNotFoundException();
        }
        return curriculum.get(chapterId);
    }

    private void lockStudent(Long studentId) {
        progress.lockStudent(studentId).orElseThrow(ResourceNotFoundException::new);
    }

    private CurriculumProgress load(Long studentId, String chapterId) {
        return progress.findByStudentIdAndChapterId(studentId, chapterId)
                .orElseGet(() -> new CurriculumProgress(studentId, chapterId));
    }

    private Long studentId(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated() || authentication.getAuthorities().stream()
                .noneMatch(authority -> "ROLE_STUDENT".equals(authority.getAuthority()))) {
            throw new AccessDeniedException("Only students may access their curriculum progress");
        }
        var user = authorization.currentUser(authentication);
        if (!"student".equalsIgnoreCase(user.getRole()) || !Boolean.TRUE.equals(user.getIsActive())) {
            throw new AccessDeniedException("Only active students may access curriculum progress");
        }
        return user.getId();
    }
}
