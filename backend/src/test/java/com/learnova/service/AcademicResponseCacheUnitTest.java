package com.learnova.service;

import com.learnova.config.GeminiApiConfig;
import com.learnova.exception.AcademicAiPolicyException;
import com.learnova.model.AcademicResponseCacheEntry;
import com.learnova.repository.AcademicResponseCacheRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.SimpleTransactionStatus;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AcademicResponseCacheUnitTest {
    @Test void activeExamIsCheckedBeforeAnyCachedAnswerRead() {
        var entries = mock(AcademicResponseCacheRepository.class);
        var policy = mock(AcademicAiPolicy.class);
        var config = mock(GeminiApiConfig.class);
        var manager = mock(PlatformTransactionManager.class);
        var cache = new AcademicResponseCache(entries, config, policy, manager);
        doThrow(new AcademicAiPolicyException()).when(policy).assertAvailableForCurrentStudent();
        assertThrows(AcademicAiPolicyException.class, () -> cache.lookup(new AcademicResponseCache.Key("scope","question","semantic",true)));
        verifyNoInteractions(entries, manager);
    }

    @Test void oldestEntryIsEvictedAtGlobalCapBeforeWriting() {
        var entries = mock(AcademicResponseCacheRepository.class);
        var policy = mock(AcademicAiPolicy.class);
        var config = mock(GeminiApiConfig.class);
        var manager = mock(PlatformTransactionManager.class);
        when(manager.getTransaction(any())).thenReturn(new SimpleTransactionStatus());
        var cache = new AcademicResponseCache(entries, config, policy, manager);
        var key = new AcademicResponseCache.Key("scope","question","semantic",true);
        var oldest = new AcademicResponseCacheEntry("old-scope","old-q","old-sem","Old answer",
                LocalDateTime.now().minusDays(1), LocalDateTime.now().plusDays(1));
        when(entries.findFirstByScopeHashAndQuestionHashAndExpiresAtAfter(eq("scope"), eq("question"), any())).thenReturn(Optional.empty());
        when(entries.count()).thenReturn(5000L);
        when(entries.findAllByOrderByCreatedAtAscIdAsc(PageRequest.of(0, 1))).thenReturn(List.of(oldest));
        cache.remember(key, "A genuine academic answer.");
        verify(entries).deleteExpired(any());
        verify(entries).deleteAllInBatch(List.of(oldest));
        verify(entries).saveAndFlush(any(AcademicResponseCacheEntry.class));
    }
}
