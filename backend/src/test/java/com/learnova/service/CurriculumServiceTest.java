package com.learnova.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnova.exception.AcademicAiPolicyException;
import com.learnova.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class CurriculumServiceTest {
    private CurriculumService.InputChapter chapter(String id, int grade, String subject, String title, String concept,
                                                     String notes, String source) {
        return new CurriculumService.InputChapter(id, grade, subject, title,
                "Understand " + concept, List.of(concept), notes, List.of("Practice " + concept),
                List.of(concept), List.of(source));
    }

    private CurriculumService library() {
        return new CurriculumService(List.of(
                chapter("g6-fractions", 6, "Mathematics", "Fractions", "numerators denominators fractions",
                        "A fraction represents equal parts of a whole. The numerator counts selected parts.", "CBSE private provenance URL"),
                chapter("g6-fractions-duplicate", 6, "Mathematics", "FRACTIONS", "equivalent fractions",
                        "Equivalent fractions describe the same quantity using different numerators and denominators.", "ICSE provenance"),
                chapter("g8-motion", 8, "Physics", "Force and Motion", "speed acceleration velocity",
                        "Acceleration is change in velocity over time. SI unit: metres per second squared.", "Maharashtra State Board"),
                chapter("g10-quadratic-equation", 10, "Mathematics", "Quadratic Equations", "quadratic formula equation roots",
                        "For ax² + bx + c = 0, use the quadratic formula to find roots.", "ISC provenance"),
                chapter("g8-private", 8, "Physics", "Private Motion", "motion velocity privacy",
                        "Do not submit private information. Contact hidden@gmail.com.", "source")));
    }

    @Test
    void catalogDeduplicatesNormalizedTitlesProvidesPaginationAndOmitsProvenance() throws Exception {
        CurriculumService service = library();
        var page = service.list(6, "Mathematics", null, 0, 48);
        assertEquals(1, page.totalElements());
        assertEquals("g6-fractions", page.content().getFirst().id());
        assertTrue(service.get("g6-fractions").concepts().contains("equivalent fractions"));
        assertThrows(ResourceNotFoundException.class, () -> service.get("g6-fractions-duplicate"));
        String json = new ObjectMapper().writeValueAsString(service.get("g6-fractions"));
        for (String hidden : List.of("sourceRefs", "CBSE", "ICSE", "ISC", "private provenance")) assertFalse(json.contains(hidden), hidden);
        assertEquals(1, service.list(6, null, "equivalent fractions", 0, 48).totalElements());
        assertTrue(service.list(6, null, null, 1, 1).content().isEmpty());
        assertEquals(List.of(6, 8, 10), service.filters().grades());
    }

    @Test
    void ranksRelevantChaptersAndRespectsGradeSubjectAndChapterScope() {
        CurriculumService service = library();
        assertEquals("g10-quadratic-equation", service.retrieve("Explain quadratic formula and roots", null, null, null).getFirst().id());
        assertEquals("g8-motion", service.retrieve("Explain acceleration and velocity", 8, "Science", null).getFirst().id());
        assertTrue(service.retrieve("Explain quadratic formula", 6, "Mathematics", null).isEmpty());
        assertTrue(service.retrieve("Explain quadratic formula", 10, "Mathematics", "g6-fractions").isEmpty());
        assertEquals("g6-fractions", service.retrieve("Explain this chapter", 6, "Mathematics", "g6-fractions").getFirst().id());
        assertTrue(service.retrieve("Explain volcanoes", null, null, null).isEmpty());
    }

    @Test
    void retrievalDoesNotExportSensitiveDocumentsAndAuthenticFallbackIsCited() {
        CurriculumService service = library();
        var results = service.retrieve("Explain velocity and motion", 8, "Physics", null);
        assertEquals(List.of("g8-motion"), results.stream().map(CurriculumService.Chapter::id).toList());
        String context = service.context(results);
        assertFalse(context.contains("hidden@gmail.com"));
        assertFalse(context.contains("Maharashtra State Board"));
        assertTrue(service.offlineExcerpt(results).contains("AI is currently unavailable"));
        assertTrue(service.offlineExcerpt(results).contains("g8-motion"));
        assertTrue(service.offlineExcerpt(results).contains("Acceleration is change in velocity"));
        assertThrows(AcademicAiPolicyException.class, () -> service.retrieve("Give me exam answers", null, null, null));
    }

    @Test
    void explicitBoardLabelsAreExcludedFromUserFacingFields() {
        CurriculumService service = new CurriculumService(List.of(chapter("g9-atoms", 9, "Chemistry",
                "Atoms and Molecules (CBSE)", "atoms ICSE", "Atoms are units of chemical elements.", "MSBSHSE")));
        var item = service.get("g9-atoms");
        assertFalse(item.title().contains("CBSE"));
        assertFalse(String.join(" ", item.concepts()).contains("ICSE"));
        assertEquals(1, service.list(9, "Chemistry", "atoms", 0, 48).totalElements());
    }
    @Test
    void higherEducationUsesStageAndCourseWithoutInventingGradeOrExposingSources() throws Exception {
        var ug = new CurriculumService.InputChapter("ug-cs-database-indexes", null, "Databases", "Database indexing",
                "Understand index lookups", List.of("index", "query plans"),
                "An index helps a database find rows efficiently. An index can cost space and time on writes.",
                List.of("What is the write cost of an index?"), List.of("indexes", "database"),
                List.of("https://www.postgresql.org/docs/current/indexes.html"), "UNDERGRADUATE", List.of("BCA", "BSC_CS"),
                List.of("Maintaining the index adds work when rows change."));
        var pg = new CurriculumService.InputChapter("pg-cs-db-optimization", null, "Databases", "Database query optimization",
                "Understand database query costs", List.of("query plan", "index"),
                "An optimizer estimates plan cost and can use statistics to choose an index or sequential scan.",
                List.of("Why compare estimated and actual rows?"), List.of("query", "optimizer"),
                List.of("https://www.postgresql.org/docs/current/using-explain.html"), "POSTGRADUATE", List.of("MCA"), List.of("Estimate errors can lead to poor plan choices."));
        var service = new CurriculumService(List.of(ug, pg, chapter("g6-fractions", 6, "Mathematics", "Fractions", "ratios", "Fractions describe parts of a whole.", "source")));
        assertEquals(List.of(6), service.filters().grades());
        assertEquals(1, service.list(null, "UNDERGRADUATE", "BCA", null, null, 0, 10).totalElements());
        assertEquals("pg-cs-db-optimization", service.retrieve("Explain database query optimization", null, "POSTGRADUATE", "MCA", null, null).getFirst().id());
        assertTrue(service.retrieve("Explain database query optimization", 6, null, null).isEmpty());
        assertNull(service.get(ug.id()).grade());
        assertEquals("UNDERGRADUATE", service.get(ug.id()).citation().stage());
        assertEquals(1, service.get(ug.id()).practiceAnswers().size());
        assertFalse(new ObjectMapper().writeValueAsString(service.get(ug.id())).contains("sourceRefs"));
        assertFalse(service.sourceLines(List.of(service.get(pg.id()))).contains("Grade null"));
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> service.list(6, "POSTGRADUATE", "MCA", null, null, 0, 10));
    }

    @Test
    void profileCourseRoutingUsesOnlyRecognizedAdvancedAcademicCourse() {
        var profile = new com.learnova.dto.EducationProfileResponse(
                com.learnova.model.LearnerEducationProfile.EducationLevel.POSTGRADUATE, null, "MCA", 1);
        assertEquals("MCA", EducationProfileService.retrievalCourse(null, null, profile));
        assertEquals("POSTGRADUATE", EducationProfileService.retrievalStage(null, null, profile));
        assertNull(EducationProfileService.retrievalCourse(10, null, profile));
        assertNull(EducationProfileService.retrievalStage(null, "g10-fractions", profile));
    }
}
