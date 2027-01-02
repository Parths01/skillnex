package com.learnova.service;

import com.learnova.dto.CurriculumProgressResponse;
import com.learnova.dto.CurriculumRecommendationResponse.Kind;
import com.learnova.dto.EducationProfileResponse;
import com.learnova.model.LearnerEducationProfile.EducationLevel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RecommendationServiceTest {
    @Mock CurriculumService curriculum;
    @Mock CurriculumProgressService progress;
    @Mock EducationProfileService profiles;
    @Mock Authentication auth;
    @InjectMocks RecommendationService service;

    @Test void defaultGradePrioritizesLowRealSelfAssessmentAndNeverCallsUnreadTopicsWeak() {
        when(profiles.getSelf(auth)).thenReturn(new EducationProfileResponse(EducationLevel.SCHOOL, 6, null, null));
        when(progress.list(auth)).thenReturn(List.of(
                new CurriculumProgressResponse("fractions", false, 2, 1, 4, Instant.now(), "self_assessed"),
                new CurriculumProgressResponse("angles", false, 1, 2, 2, Instant.now(), "self_assessed"),
                new CurriculumProgressResponse("done", true, 0, 0, 0, Instant.now(), "self_assessed"),
                new CurriculumProgressResponse("outside", false, 1, 0, 2, Instant.now(), "self_assessed")));
        when(curriculum.list(6, "SCHOOL", null, "Mathematics", null, 0, 100)).thenReturn(page(List.of(
                chapter("untouched", "Geometry", 6, "SCHOOL", List.of()),
                chapter("done", "Number patterns", 6, "SCHOOL", List.of()),
                chapter("angles", "Angles", 6, "SCHOOL", List.of()),
                chapter("fractions", "Fractions", 6, "SCHOOL", List.of()))));
        var result = service.recommend(auth, null, null, null, "Mathematics");
        assertEquals(6, result.grade());
        assertEquals(List.of(Kind.WEAK, Kind.CONTINUE, Kind.NEXT, Kind.REVISE), result.recommendations().stream().map(x -> x.kind()).toList());
        assertEquals(25, result.recommendations().getFirst().scorePercent());
        assertTrue(result.recommendations().getFirst().reason().contains("self-assessment"));
        assertNull(result.recommendations().get(2).scorePercent());
        assertEquals(0, result.recommendations().get(2).attemptCount());
        verify(progress).list(auth);
    }

    @Test void explicitAdvancedCourseHasNullableGradeAndLabelsStarterCoverage() {
        when(profiles.getSelf(auth)).thenReturn(EducationProfileResponse.empty());
        when(progress.list(auth)).thenReturn(List.of());
        when(curriculum.list(null, "POSTGRADUATE", "MCA", null, null, 0, 100)).thenReturn(page(List.of(
                chapter("mca-algorithms", "Algorithms", null, "POSTGRADUATE", List.of("MCA")))));
        var result = service.recommend(auth, null, "POSTGRADUATE", "MCA", null);
        assertNull(result.grade());
        assertEquals("MCA", result.course());
        assertEquals(Kind.NEXT, result.recommendations().getFirst().kind());
        assertNull(result.recommendations().getFirst().grade());
        assertTrue(result.message().contains("not a complete syllabus"));
    }

    @Test void deniesOtherRolesBeforeReadingProfileOrCatalog() {
        when(progress.list(auth)).thenThrow(new AccessDeniedException("denied"));
        assertThrows(AccessDeniedException.class, () -> service.recommend(auth, 6, null, null, null));
        verifyNoInteractions(profiles, curriculum);
    }

    @Test void noProfileDoesNotInventAGradeAndConflictingFiltersAreRejected() {
        when(progress.list(auth)).thenReturn(List.of());
        when(profiles.getSelf(auth)).thenReturn(EducationProfileResponse.empty());
        assertTrue(service.recommend(auth, null, null, null, null).recommendations().isEmpty());
        assertThrows(ResponseStatusException.class, () -> service.recommend(auth, 6, "POSTGRADUATE", null, null));
        verifyNoInteractions(curriculum);
    }

    private CurriculumService.CatalogPage page(List<CurriculumService.ChapterSummary> entries) {
        return new CurriculumService.CatalogPage(entries, 0, 100, entries.size(), 1, true, true);
    }
    private CurriculumService.ChapterSummary chapter(String id, String title, Integer grade, String stage, List<String> courses) {
        return new CurriculumService.ChapterSummary(id, grade, "Mathematics", title, "Summary", List.of(), stage, courses);
    }
}
