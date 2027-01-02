package com.learnova.service;

import com.learnova.dto.EducationProfileResponse;
import com.learnova.model.AcademicResponseCacheEntry;
import com.learnova.model.LearnerEducationProfile.EducationLevel;
import com.learnova.repository.AcademicResponseCacheRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class AcademicResponseCacheIntegrationTest {
    @Autowired AcademicResponseCache cache;
    @Autowired AcademicResponseCacheRepository entries;
    private static final List<CurriculumService.Chapter> SOURCES = List.of(
            new CurriculumService.Chapter("g8-photosynthesis", 8, "Biology", "Photosynthesis",
                    "Plants convert light energy.", List.of("chlorophyll"), "Plants use water, carbon dioxide and light.", List.of(), List.of("photosynthesis")));
    private static final String ANSWER = "Photosynthesis converts light energy into chemical energy in plants.";

    @BeforeEach void cleanBefore() { entries.deleteAllInBatch(); }
    @AfterEach void cleanAfter() { entries.deleteAllInBatch(); }

    private AcademicResponseCache.Key key(String question, Integer grade, String subject, EducationProfileResponse profile) {
        return cache.prepare(question, grade, subject, null, profile, false, false, false, SOURCES).orElseThrow();
    }

    @Test void exactAndHighConfidenceNearDuplicateArePersistedAndReused() {
        var first = key("What is photosynthesis?", 8, "Biology", null);
        var equivalent = key("Please explain photosynthesis.", 8, "Biology", null);
        assertNotEquals(first.questionHash(), equivalent.questionHash());
        assertEquals(first.semanticHash(), equivalent.semanticHash());
        cache.remember(first, ANSWER);
        assertEquals(1, entries.count());
        assertEquals(ANSWER, cache.lookup(first).orElseThrow());
        assertEquals(ANSWER, cache.lookup(equivalent).orElseThrow());
        cache.remember(first, ANSWER);
        assertEquals(1, entries.count());
        var saved = entries.findAll().getFirst();
        assertEquals(64, saved.getQuestionHash().length());
        assertEquals(64, saved.getScopeHash().length());
        assertFalse(saved.getScopeHash().contains("Biology"));
        assertTrue(saved.getExpiresAt().isAfter(saved.getCreatedAt().plusDays(29)));
    }

    @Test void differentScopeCourseNumbersAndQuestionMeaningNeverReuseAnswer() {
        var first = key("What is photosynthesis?", 8, "Biology", null);
        cache.remember(first, ANSWER);
        assertTrue(cache.lookup(key("Explain photosynthesis.", 9, "Biology", null)).isEmpty());
        assertTrue(cache.lookup(key("Explain photosynthesis.", 8, "Chemistry", null)).isEmpty());
        assertTrue(cache.lookup(key("Explain photosynthesis.", 8, "Biology",
                new EducationProfileResponse(EducationLevel.UNDERGRADUATE, null, "Life Sciences", 1))).isEmpty());
        assertTrue(cache.lookup(key("Explain limitations of photosynthesis.", 8, "Biology", null)).isEmpty());
        var revisedSource = List.of(new CurriculumService.Chapter("g8-photosynthesis", 8, "Biology", "Photosynthesis",
                "Changed study summary.", List.of("chlorophyll"), "New explanation.", List.of(), List.of()));
        var revised = cache.prepare("What is photosynthesis?", 8, "Biology", null, null,
                false, false, false, revisedSource).orElseThrow();
        assertTrue(cache.lookup(revised).isEmpty());

        var numeric = key("Solve x + 2 = 5", 8, "Biology", null);
        cache.remember(numeric, "The requested mathematical example gives x = 3.");
        assertFalse(numeric.nearEligible());
        assertTrue(cache.lookup(key("Solve x + 3 = 5", 8, "Biology", null)).isEmpty());
        assertNotEquals(key("Calculate x²", 8, "Biology", null).questionHash(),
                key("Calculate x2", 8, "Biology", null).questionHash());
    }

    @Test void expiredUnsafeAndConversationDependentAnswersAreNotReused() {
        var key = key("Explain photosynthesis.", 8, "Biology", null);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        entries.saveAndFlush(new AcademicResponseCacheEntry(key.scopeHash(), key.questionHash(), key.semanticHash(),
                ANSWER, now.minusDays(31), now.minusDays(1)));
        assertTrue(cache.lookup(key).isEmpty());
        cache.remember(key, "AI is currently unavailable. Here is directly matching curated study material.");
        cache.remember(key, "Please contact personal@gmail.com for study notes.");
        cache.remember(key, "SKILLNEX_REFUSAL");
        assertEquals(1, entries.count());
        cache.remember(key, ANSWER);
        assertEquals(1, entries.count());
        assertEquals(ANSWER, cache.lookup(key).orElseThrow());
        assertTrue(cache.prepare("Explain photosynthesis.", 8, "Biology", null, null, true, false, false, SOURCES).isEmpty());
        assertTrue(cache.prepare("Explain photosynthesis.", 8, "Biology", null, null, false, true, false, SOURCES).isEmpty());
        assertTrue(cache.prepare("Explain photosynthesis.", 8, "Biology", null, null, false, false, false, List.of()).isEmpty());
        assertTrue(cache.prepare("Explain my private records.", 8, "Biology", null, null, false, false, false, SOURCES).isEmpty());
    }
}
