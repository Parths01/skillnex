package com.learnova.service;

import com.learnova.dto.CurriculumProgressResponse;
import com.learnova.dto.CurriculumRecommendationResponse;
import com.learnova.dto.CurriculumRecommendationResponse.Item;
import com.learnova.dto.CurriculumRecommendationResponse.Kind;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Service
public class RecommendationService {
    private static final Set<String> STAGES = Set.of("SCHOOL", "JUNIOR_COLLEGE", "UNDERGRADUATE", "POSTGRADUATE");
    private static final int LIMIT = 6;
    private final CurriculumService curriculum;
    private final CurriculumProgressService progress;
    private final EducationProfileService profiles;

    public RecommendationService(CurriculumService curriculum, CurriculumProgressService progress,
                                 EducationProfileService profiles) {
        this.curriculum = curriculum;
        this.progress = progress;
        this.profiles = profiles;
    }

    @Transactional(readOnly = true)
    public CurriculumRecommendationResponse recommend(Authentication authentication, Integer requestedGrade,
                                                     String requestedStage, String requestedCourse, String requestedSubject) {
        var ownProgress = progress.list(authentication);
        var profile = profiles.getSelf(authentication);
        String stage = normalized(requestedStage, 32);
        String course = normalized(requestedCourse, 120);
        String subject = requestedSubject == null || requestedSubject.isBlank() ? null : requestedSubject.strip();
        if (subject != null && subject.length() > 120 || stage != null && !STAGES.contains(stage)
                || requestedGrade != null && (requestedGrade < 1 || requestedGrade > 12)) throw invalid();
        Integer grade = requestedGrade;
        if (grade != null) {
            String gradeStage = grade < 11 ? "SCHOOL" : "JUNIOR_COLLEGE";
            if (stage != null && !gradeStage.equals(stage) || course != null) throw invalid();
            stage = gradeStage;
        } else {
            String profileStage = profile.educationLevel() == null ? null : profile.educationLevel().name();
            if (stage == null && STAGES.contains(Objects.toString(profileStage, ""))) stage = profileStage;
            if (stage != null && stage.equals(profileStage)) {
                if (grade == null) grade = profile.grade();
                if (course == null && grade == null)
                    course = EducationProfileService.retrievalCourse(null, null, profile);
            }
        }
        if (stage == null || (Set.of("SCHOOL", "JUNIOR_COLLEGE").contains(stage) && grade == null)) {
            return new CurriculumRecommendationResponse(null, stage, course, subject,
                    "Choose your education profile or select a grade or higher-education study level to see suggestions.", List.of());
        }
        if (grade != null && course != null) throw invalid();
        Map<String, CurriculumProgressResponse> history = new HashMap<>();
        ownProgress.forEach(row -> history.put(row.chapterId(), row));
        List<Item> candidates = new ArrayList<>();
        int page = 0;
        CurriculumService.CatalogPage found;
        do {
            found = curriculum.list(grade, stage, course, subject, null, page++, 100);
            for (var chapter : found.content()) candidates.add(item(chapter, history.get(chapter.id())));
        } while (!found.last());
        candidates.sort(Comparator.comparingInt((Item x) -> x.kind().ordinal())
                .thenComparing(x -> x.kind() == Kind.WEAK ? x.scorePercent() : Integer.MAX_VALUE)
                .thenComparing(Item::subject, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(Item::title, String.CASE_INSENSITIVE_ORDER));
        String message = candidates.isEmpty() ? "No curated study materials match these filters. Try another subject or study level."
                : grade == null && course == null ? "Suggested higher-education starter topics; these are not a complete course syllabus. Practice scores are self-assessed."
                : grade == null ? "Suggested starter topics for the selected course; these are not a complete syllabus. Practice scores are self-assessed."
                : "Study suggestions are based on your own completed chapters and self-assessed practice, not verified mastery.";
        return new CurriculumRecommendationResponse(grade, stage, course, subject, message,
                candidates.stream().limit(LIMIT).toList());
    }

    private Item item(CurriculumService.ChapterSummary chapter, CurriculumProgressResponse row) {
        int attempts = row == null ? 0 : row.attempts();
        Integer accuracy = row == null || attempts <= 0 || row.totalQuestions() <= 0 ? null
                : (int) (100L * row.correctAnswers() / row.totalQuestions());
        Kind kind;
        String reason;
        if (accuracy != null && accuracy < 60) {
            kind = Kind.WEAK;
            reason = "Your recorded self-assessment is " + accuracy + "% (" + row.correctAnswers() + "/" + row.totalQuestions() + "). Revisit the notes and try practice again.";
        } else if (row != null && !row.completed() && attempts > 0) {
            kind = Kind.CONTINUE;
            reason = "You have recorded practice but have not marked this chapter complete.";
        } else if (row == null || !row.completed()) {
            kind = Kind.NEXT;
            reason = "No practice has been recorded for this chapter. Explore the notes and try the practice prompts.";
        } else {
            kind = Kind.REVISE;
            reason = "You marked this chapter complete. Revisit it to reinforce your understanding.";
        }
        return new Item(chapter.id(), chapter.grade(), chapter.stage(), chapter.courses(), chapter.subject(), chapter.title(), kind, reason, accuracy, attempts);
    }

    private String normalized(String value, int max) {
        if (value == null || value.isBlank()) return null;
        if (value.length() > max) throw invalid();
        return value.strip().toUpperCase(Locale.ROOT);
    }
    private ResponseStatusException invalid() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid recommendation filter");
    }
}
