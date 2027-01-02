package com.learnova.service;

import com.learnova.config.GeminiApiConfig;
import com.learnova.dto.EducationProfileResponse;
import com.learnova.model.AcademicResponseCacheEntry;
import com.learnova.repository.AcademicResponseCacheRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.text.Normalizer;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.*;
import java.util.regex.Pattern;

@Service
public class AcademicResponseCache {
    private static final Logger log = LoggerFactory.getLogger(AcademicResponseCache.class);
    private static final String POLICY_VERSION = "academic-policy-v1-cache-v1";
    private static final int MAX_ENTRIES = 5000;
    private static final int TTL_DAYS = 30;
    private static final int MAX_ANSWER_CHARS = 12_000;
    // No account-specific pronouns, directed action, live advice or conversational references in shared cache keys.
    private static final Pattern PERSONAL_OR_CONTEXTUAL = Pattern.compile(
            "(?i)\\b(?:my|mine|our|ours|i am|i have|i need|i want|we are|we have|you said|previous|earlier|above|below|this answer|last answer|that answer|continue|again|same as before)\\b");
    private static final Pattern DIRECT_STUDY = Pattern.compile(
            "(?i)^(?:please\\s+)?(?:can you\\s+)?(?:what (?:is|are)|define|explain|describe|tell me about|summari[sz]e|how (?:does|do|is|are)|why (?:does|do|is|are)|calculate|solve|evaluate|compute|find|differentiate|integrate|compare)\\b");
    private static final Pattern CONCEPT_LEAD = Pattern.compile(
            "(?i)^(?:please\\s+)?(?:can you\\s+)?(?:what (?:is|are)|define|explain|describe|tell me about)\\s+(?:the\\s+|a\\s+|an\\s+)?");
    // Numerical input, code, negation, comparisons and task-specific modifiers get exact lookup only.
    private static final Pattern COMPLEX_QUERY = Pattern.compile(
            "[\\p{N}\\p{Sm}\\r\\n\\t+*/=<>^%(){}\\[\\]`'\"-]|\\b[A-Z]\\b|(?i:\\b(?:calculate|solve|evaluate|compute|find|convert|differentiate|integrate|compare|difference|not|except|without|advantages|disadvantages|example|examples|syntax|output|code|algorithm|steps|types|causes|effects|applications|importance|benefits|limitations)\\b)");

    private final AcademicResponseCacheRepository entries;
    private final GeminiApiConfig config;
    private final AcademicAiPolicy policy;
    private final TransactionTemplate write;
    private final TransactionTemplate read;
    private final Object writeLock = new Object();

    public record Key(String scopeHash, String questionHash, String semanticHash, boolean nearEligible) {}
    public record CachedAnswer(Long entryId, String text) {}
    public record Lookup(CachedAnswer answer, boolean heldForReview) {
        public static Lookup miss() { return new Lookup(null, false); }
        public static Lookup held() { return new Lookup(null, true); }
        public static Lookup hit(AcademicResponseCacheEntry entry) {
            return new Lookup(new CachedAnswer(entry.getId(), entry.getAnswerText()), false);
        }
    }
    public static final String REVIEW_NOTICE =
            "Learner reports flagged a saved explanation as potentially unreliable. Here is matching curated study material instead (no new AI answer generated).\n\n";

    public AcademicResponseCache(AcademicResponseCacheRepository entries, GeminiApiConfig config,
                                 AcademicAiPolicy policy, PlatformTransactionManager transactions) {
        this.entries = entries;
        this.config = config;
        this.policy = policy;
        this.write = new TransactionTemplate(transactions);
        this.write.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.read = new TransactionTemplate(transactions);
        this.read.setReadOnly(true);
        this.read.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /** Eligibility is deliberately narrow: standalone questions grounded in public curated chapters only. */
    public Optional<Key> prepare(String question, Integer effectiveGrade, String subject, String chapterId,
                                 EducationProfileResponse profile, boolean historyRequired,
                                 boolean privateContext, boolean explicitRevision, List<CurriculumService.Chapter> chapters) {
        if (historyRequired || privateContext || chapters == null || chapters.isEmpty()
                || question == null || question.length() > 1_000 || !AcademicAiPolicy.safeText(question)
                || !DIRECT_STUDY.matcher(question.strip()).find() || PERSONAL_OR_CONTEXTUAL.matcher(question).find()) return Optional.empty();
        String normalized = normalizedQuestion(question);
        // NFC preserves superscripts and mathematical symbols; whitespace and indentation remain significant.
        // Never merge two calculations or code samples by collapsing their internal whitespace.
        String questionHash = hash(Normalizer.normalize(question, Normalizer.Form.NFC).strip());
        String semantic = normalized;
        boolean nearEligible = CONCEPT_LEAD.matcher(normalized).find() && !COMPLEX_QUERY.matcher(question).find();
        if (nearEligible) {
            semantic = CONCEPT_LEAD.matcher(normalized).replaceFirst("").toLowerCase(Locale.ROOT)
                    .replaceAll("[^\\p{L}\\p{M}\\p{N} ]+", " ").replaceAll("\\s+", " ").strip();
            if (semantic.length() < 3) nearEligible = false;
        }
        // Pure substantive token equality is a conservative 100% lexical-overlap threshold; preserve their order.
        String semanticHash = nearEligible ? hash(semantic) : questionHash;
        String subjectScope = subject == null || subject.isBlank()
                ? String.join("|", chapters.stream().map(CurriculumService.Chapter::subject).map(this::canonical).distinct().sorted().toList())
                : canonical(subject);
        // Hash every contextual field, including education/course preferences. Never persist raw question/profile text.
        StringBuilder scope = new StringBuilder();
        component(scope, POLICY_VERSION);
        component(scope, hash(AcademicAiPolicy.SYSTEM_INSTRUCTION));
        component(scope, config.getModel());
        component(scope, Objects.toString(effectiveGrade, ""));
        component(scope, subjectScope);
        component(scope, Objects.toString(chapterId, ""));
        component(scope, EducationProfileService.depthLabel(profile));
        component(scope, Boolean.toString(explicitRevision));
        for (CurriculumService.Chapter chapter : chapters) {
            component(scope, chapter.id());
            // School stages already follow from the grade. Higher-ed course metadata is explicit.
            if (chapter.grade() == null) {
                component(scope, chapter.stage());
                component(scope, String.join("|", chapter.courses()));
            }
            // Content revision and order are included so changed public source material invalidates prior answers.
            component(scope, hash(chapter.grade() + "|" + chapter.subject() + "|" + chapter.title() + "|" + chapter.summary() + "|" + chapter.notes()));
        }
        return Optional.of(new Key(hash(scope.toString()), questionHash, semanticHash, nearEligible));
    }

    /** Retained convenience method for callers interested only in answer text. */
    public Optional<String> lookup(Key key) {
        return Optional.ofNullable(lookupResult(key).answer()).map(CachedAnswer::text);
    }

    public Lookup lookupResult(Key key) {
        // Do not permit an active assessment to retrieve previously generated answers.
        policy.assertAvailableForCurrentStudent();
        if (key == null) return Lookup.miss();
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        try {
            Lookup found = read.execute(status -> {
                var exact = entries.findFirstByScopeHashAndQuestionHashAndExpiresAtAfter(key.scopeHash, key.questionHash, now);
                if (exact.isPresent()) {
                    if (exact.get().requiresReview()) return Lookup.held();
                    if (cacheableOutput(exact.get().getAnswerText())) return Lookup.hit(exact.get());
                }
                if (!key.nearEligible) return Lookup.miss();
                var near = entries.findByScopeHashAndSemanticHashAndExpiresAtAfterOrderByCreatedAtDesc(
                        key.scopeHash, key.semanticHash, now, PageRequest.of(0, 8));
                // Treat equivalent prompts conservatively: do not circumvent a held explanation with near lookup.
                if (near.stream().anyMatch(AcademicResponseCacheEntry::requiresReview)) return Lookup.held();
                return near.stream().filter(entry -> cacheableOutput(entry.getAnswerText()))
                        .findFirst().map(Lookup::hit).orElseGet(Lookup::miss);
            });
            return found == null ? Lookup.miss() : found;
        } catch (RuntimeException exception) {
            log.warn("Academic response cache read unavailable ({})", exception.getClass().getSimpleName());
            return Lookup.miss();
        }
    }

    /** Invoke only after a real provider success, before adding display labels or fallback text. */
    public Optional<CachedAnswer> remember(Key key, String answer) {
        if (key == null || !cacheableOutput(answer)) return Optional.empty();
        policy.assertAvailableForCurrentStudent();
        synchronized (writeLock) {
            try {
                Optional<CachedAnswer> saved = write.execute(status -> {
                    LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
                    entries.deleteExpired(now);
                    var existing = entries.findFirstByScopeHashAndQuestionHashAndExpiresAtAfter(key.scopeHash, key.questionHash, now);
                    if (existing.isPresent()) {
                        // Issue feedback only for the exact content stored, not a different answer from a concurrent request.
                        return existing.filter(entry -> !entry.requiresReview() && answer.strip().equals(entry.getAnswerText()))
                                .map(entry -> new CachedAnswer(entry.getId(), entry.getAnswerText()));
                    }
                    long count = entries.count();
                    if (count >= MAX_ENTRIES) {
                        int remove = (int) Math.min(Integer.MAX_VALUE, count - MAX_ENTRIES + 1);
                        entries.deleteAllInBatch(entries.findAllByOrderByCreatedAtAscIdAsc(PageRequest.of(0, remove)));
                    }
                    var entry = entries.saveAndFlush(new AcademicResponseCacheEntry(key.scopeHash, key.questionHash,
                            key.semanticHash, answer.strip(), now, now.plusDays(TTL_DAYS)));
                    return entry == null ? Optional.empty() : Optional.of(new CachedAnswer(entry.getId(), entry.getAnswerText()));
                });
                return saved == null ? Optional.empty() : saved;
            } catch (RuntimeException exception) {
                // Cache persistence is opportunistic; a DB cache failure must not replace a valid answer.
                log.warn("Academic response cache write unavailable ({})", exception.getClass().getSimpleName());
                return Optional.empty();
            }
        }
    }

    private boolean cacheableOutput(String answer) {
        if (answer == null || answer.isBlank() || answer.length() > MAX_ANSWER_CHARS || !AcademicAiPolicy.safeText(answer)) return false;
        String lower = answer.toLowerCase(Locale.ROOT);
        return !lower.startsWith("ai is currently unavailable") && !lower.startsWith("study ai is temporarily unavailable")
                && !lower.startsWith("i cannot") && !lower.startsWith("i can't") && !lower.startsWith("i’m sorry")
                && !lower.startsWith("i'm sorry") && !lower.startsWith("skillnex ai supports");
    }

    private String canonical(String value) { return normalizedQuestion(value).toLowerCase(Locale.ROOT); }
    private static String normalizedQuestion(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFKC).strip().replaceAll("\\s+", " ");
    }
    private static void component(StringBuilder target, String value) {
        String safe = value == null ? "" : value;
        target.append(safe.length()).append(':').append(safe).append(';');
    }
    private static String hash(String value) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 unavailable", impossible);
        }
    }
}
