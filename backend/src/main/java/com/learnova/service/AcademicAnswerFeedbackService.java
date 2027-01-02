package com.learnova.service;

import com.learnova.dto.AcademicAnswerFeedbackRequest;
import com.learnova.dto.AcademicAnswerFeedbackResponse;
import com.learnova.model.AcademicAnswerFeedback;
import com.learnova.repository.AcademicAnswerFeedbackRepository;
import com.learnova.repository.AcademicResponseCacheRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;

@Service
public class AcademicAnswerFeedbackService {
    private static final int MAX_VOTES_PER_ANSWER = 100;
    private static final long RECEIPT_TTL_SECONDS = 86400;
    private final AcademicResponseCacheRepository entries;
    private final AcademicAnswerFeedbackRepository votes;
    private final ResourceAuthorizationService authorization;
    private final AcademicAiPolicy policy;
    private final byte[] feedbackSecret;

    public AcademicAnswerFeedbackService(AcademicResponseCacheRepository entries,
            AcademicAnswerFeedbackRepository votes, ResourceAuthorizationService authorization,
            AcademicAiPolicy policy, @Value("${jwt.secret}") String secret) {
        this.entries = entries;
        this.votes = votes;
        this.authorization = authorization;
        this.policy = policy;
        // Domain-specific derived key. Receipt cannot be interpreted as a session JWT.
        this.feedbackSecret = hmac(secret.getBytes(StandardCharsets.UTF_8), "skillnex-academic-feedback-key-v1");
    }

    /** Issue only for an actual successfully persisted public answer seen by this student. */
    public String receiptFor(AcademicResponseCache.CachedAnswer answer) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (answer == null || answer.entryId() == null || !isStudent(auth)) return null;
        Long student;
        try {
            student = requireStudent(auth);
        } catch (RuntimeException unavailable) {
            // Receipt issuance must never cause a valid academic answer to disappear.
            return null;
        }
        long expires = Instant.now().getEpochSecond() + RECEIPT_TTL_SECONDS;
        String prefix = "v1." + answer.entryId() + "." + expires;
        return prefix + "." + signature(prefix, student);
    }

    @Transactional
    public AcademicAnswerFeedbackResponse record(AcademicAnswerFeedbackRequest request, Authentication auth) {
        Long student = requireStudent(auth);
        policy.assertAvailableForCurrentStudent();
        if (request == null || request.helpful() == null || request.receipt() == null) throw invalid();
        Long id = verifyReceipt(request.receipt(), student);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        // One short transaction serializes votes for this cache row and prevents concurrent duplicate inserts.
        var entry = entries.lockById(id).filter(e -> e.getExpiresAt().isAfter(now))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Study answer no longer available"));
        String voter = HexFormat.of().formatHex(hmac(feedbackSecret, "voter-v1:" + id + ":" + student));
        var existing = votes.findByCacheEntry_IdAndVoterHash(id, voter);
        if (existing.isPresent()) return new AcademicAnswerFeedbackResponse(existing.get().isHelpful());
        if (votes.countByCacheEntry_Id(id) >= MAX_VOTES_PER_ANSWER) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Feedback limit reached for this answer");
        }
        votes.saveAndFlush(new AcademicAnswerFeedback(entry, voter, request.helpful(), now));
        long negative = votes.countByCacheEntry_IdAndHelpful(id, false);
        long positive = votes.countByCacheEntry_IdAndHelpful(id, true);
        // An isolated dislike never invalidates content. Once held, it stays held until normal cache expiry/eviction.
        if (negative >= 3 && negative >= 2 * positive) entry.markForReview(now);
        return new AcademicAnswerFeedbackResponse(request.helpful());
    }

    private boolean isStudent(Authentication auth) {
        return auth != null && auth.isAuthenticated() && auth.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_STUDENT".equals(authority.getAuthority()));
    }

    private Long requireStudent(Authentication auth) {
        if (!isStudent(auth)) throw new AccessDeniedException("Only learners can submit answer feedback");
        var user = authorization.currentUser(auth);
        if (!"student".equalsIgnoreCase(user.getRole()) || !Boolean.TRUE.equals(user.getIsActive())) {
            throw new AccessDeniedException("Only active learners can submit answer feedback");
        }
        return user.getId();
    }

    private String signature(String prefix, Long student) {
        return HexFormat.of().formatHex(hmac(feedbackSecret, "receipt-v1:" + prefix + ":" + student));
    }

    private Long verifyReceipt(String receipt, Long student) {
        if (!receipt.matches("v1[.][0-9]{1,19}[.][0-9]{1,19}[.][0-9a-f]{64}")) throw invalid();
        String[] parts = receipt.split("\\.");
        try {
            long entryId = Long.parseLong(parts[1]);
            long expiry = Long.parseLong(parts[2]);
            long now = Instant.now().getEpochSecond();
            String prefix = String.join(".", parts[0], parts[1], parts[2]);
            if (entryId <= 0 || expiry <= now || expiry > now + RECEIPT_TTL_SECONDS
                    || !MessageDigest.isEqual(signature(prefix, student).getBytes(StandardCharsets.US_ASCII),
                        parts[3].getBytes(StandardCharsets.US_ASCII))) throw invalid();
            return entryId;
        } catch (NumberFormatException malformed) {
            throw invalid();
        }
    }

    private static ResponseStatusException invalid() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid or expired study feedback receipt");
    }

    private static byte[] hmac(byte[] key, String value) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(value.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException failure) {
            throw new IllegalStateException("Unable to sign study feedback receipt", failure);
        }
    }
}
