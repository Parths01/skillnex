package com.learnova.repository;

import com.learnova.model.AcademicResponseCacheEntry;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AcademicResponseCacheRepository extends JpaRepository<AcademicResponseCacheEntry, Long> {
    Optional<AcademicResponseCacheEntry> findFirstByScopeHashAndQuestionHashAndExpiresAtAfter(
            String scopeHash, String questionHash, LocalDateTime now);
    List<AcademicResponseCacheEntry> findByScopeHashAndSemanticHashAndExpiresAtAfterOrderByCreatedAtDesc(
            String scopeHash, String semanticHash, LocalDateTime now, Pageable page);
    List<AcademicResponseCacheEntry> findAllByOrderByCreatedAtAscIdAsc(Pageable page);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM AcademicResponseCacheEntry c WHERE c.id = :id")
    Optional<AcademicResponseCacheEntry> lockById(@Param("id") Long id);
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("DELETE FROM AcademicResponseCacheEntry c WHERE c.expiresAt <= :now")
    int deleteExpired(@Param("now") LocalDateTime now);
}
