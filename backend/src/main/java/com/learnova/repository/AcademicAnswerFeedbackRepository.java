package com.learnova.repository;

import com.learnova.model.AcademicAnswerFeedback;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AcademicAnswerFeedbackRepository extends JpaRepository<AcademicAnswerFeedback, Long> {
    Optional<AcademicAnswerFeedback> findByCacheEntry_IdAndVoterHash(Long cacheEntryId, String voterHash);
    long countByCacheEntry_IdAndHelpful(Long cacheEntryId, boolean helpful);
    long countByCacheEntry_Id(Long cacheEntryId);
}
