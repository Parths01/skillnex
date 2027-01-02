package com.learnova.service;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnova.dto.CurriculumCitation;
import com.learnova.exception.ResourceNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import java.io.IOException;
import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
public class CurriculumService {
    private static final Logger log = LoggerFactory.getLogger(CurriculumService.class);
    private static final Pattern BOARD_LABEL = Pattern.compile("(?i)\\b(?:CBSE|ICSE|ISC|Maharashtra State Board of Secondary and Higher Secondary Education|Maharashtra State Board|MSBSHSE|NCERT|CISCE|Balbharati)\\b");
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+");
    private static final Set<String> STOP = Set.of("a","an","and","are","as","at","be","by","can","class","chapter",
            "could","define","do","does","explain","example","examples","for","from","give","grade","how","i","in",
            "is","it","learn","me","meaning","my","notes","of","on","or","please","practice","question","questions",
            "show","solve","study","summary","tell","that","the","their","this","to","topic","understand","use","was",
            "what","when","where","which","why","will","with","would","you","your");

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record InputChapter(String id, Integer grade, String subject, String title, String summary,
                               List<String> concepts, String notes, List<String> practice, List<String> keywords,
                               List<String> sourceRefs) {}

    public record Chapter(String id, int grade, String subject, String title, String summary,
                          List<String> concepts, String notes, List<String> practice, List<String> keywords) {
        public CurriculumCitation citation() { return new CurriculumCitation(id, grade, subject, title); }
        public ChapterSummary preview() { return new ChapterSummary(id, grade, subject, title, summary, concepts); }
    }
    public record ChapterSummary(String id, int grade, String subject, String title, String summary, List<String> concepts) {}
    public record CatalogPage(List<ChapterSummary> content, int number, int size, int totalElements,
                              int totalPages, boolean first, boolean last) {}
    public record Filters(List<Integer> grades, List<String> subjects) {}
    private record Indexed(Chapter chapter, Map<String, Integer> terms, int length) {}
    private record Ranked(Indexed document, double score) {}

    private final List<Indexed> documents;
    private final Map<String, Chapter> byId;
    private final Map<String, Integer> documentFrequency;
    private final double averageLength;

    @Autowired
    public CurriculumService(ObjectMapper mapper) {
        this(readLibrary(mapper));
    }

    // Isolated constructor for deterministic retrieval tests.
    CurriculumService(List<InputChapter> input) {
        Map<String, Chapter> deduplicated = new LinkedHashMap<>();
        Set<String> ids = new HashSet<>();
        int skipped = 0;
        for (InputChapter entry : input) {
            Chapter chapter = clean(entry);
            if (chapter == null) { skipped++; continue; }
            String key = chapter.grade + "|" + canonical(chapter.subject) + "|" + canonical(chapter.title);
            if (deduplicated.containsKey(key)) {
                Chapter previous = deduplicated.get(key);
                deduplicated.put(key, merge(previous, chapter));
            } else if (ids.add(chapter.id)) {
                deduplicated.put(key, chapter);
            } else {
                skipped++;
            }
        }
        List<Chapter> chapters = deduplicated.values().stream().sorted(Comparator.comparingInt(Chapter::grade)
                .thenComparing(Chapter::subject, String.CASE_INSENSITIVE_ORDER).thenComparing(Chapter::title, String.CASE_INSENSITIVE_ORDER)).toList();
        Map<String, Chapter> index = new LinkedHashMap<>();
        Map<String, Integer> frequency = new HashMap<>();
        List<Indexed> mutable = new ArrayList<>();
        for (Chapter chapter : chapters) {
            index.put(chapter.id, chapter);
            Map<String, Integer> terms = new HashMap<>();
            addTerms(terms, chapter.title, 5);
            addTerms(terms, String.join(" ", chapter.keywords), 4);
            addTerms(terms, String.join(" ", chapter.concepts), 3);
            addTerms(terms, chapter.summary, 2);
            addTerms(terms, chapter.notes, 1);
            addTerms(terms, chapter.subject, 1);
            terms.keySet().forEach(token -> frequency.merge(token, 1, Integer::sum));
            int length = terms.values().stream().mapToInt(Integer::intValue).sum();
            mutable.add(new Indexed(chapter, Map.copyOf(terms), Math.max(length, 1)));
        }
        this.documents = List.copyOf(mutable);
        this.byId = Map.copyOf(index);
        this.documentFrequency = Map.copyOf(frequency);
        this.averageLength = documents.stream().mapToInt(Indexed::length).average().orElse(1.0);
        log.info("Curriculum catalog loaded: {} unique chapters; {} invalid/conflicting records skipped", documents.size(), skipped);
    }

    private static List<InputChapter> readLibrary(ObjectMapper mapper) {
        List<InputChapter> entries = new ArrayList<>();
        try {
            Resource[] resources = new PathMatchingResourcePatternResolver().getResources("classpath*:curriculum/*.json");
            Arrays.sort(resources, Comparator.comparing(resource -> Objects.toString(resource.getFilename(), "")));
            for (Resource resource : resources) {
                try (var stream = resource.getInputStream()) {
                    List<InputChapter> fileEntries = mapper.readValue(stream, new TypeReference<List<InputChapter>>() {});
                    if (fileEntries != null) entries.addAll(fileEntries);
                } catch (IOException exception) {
                    // Invalid curated resource means an incomplete catalog; fail startup rather than silently omit it.
                    throw new IllegalStateException("Invalid curriculum resource: " + resource.getFilename(), exception);
                }
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Could not load curriculum resources", exception);
        }
        return entries;
    }

    public CatalogPage list(Integer grade, String subject, String query, int page, int size) {
        validateGrade(grade);
        if (page < 0 || size < 1 || size > 100 || (query != null && query.length() > 150)
                || (subject != null && subject.length() > 120)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid curriculum filter");
        }
        List<Chapter> filtered = documents.stream().filter(doc -> matchesScope(doc.chapter, grade, subject))
                .filter(doc -> query == null || query.isBlank() || matchingQuery(doc, query))
                .map(Indexed::chapter).toList();
        long start = (long) page * size;
        int from = (int) Math.min(start, filtered.size());
        int to = Math.min(filtered.size(), from + size);
        int pages = (filtered.size() + size - 1) / size;
        return new CatalogPage(filtered.subList(from, to).stream().map(Chapter::preview).toList(), page, size,
                filtered.size(), pages, page == 0, page >= pages - 1);
    }

    public Chapter get(String id) {
        Chapter chapter = byId.get(id);
        if (chapter == null) throw new ResourceNotFoundException();
        return chapter;
    }

    public Filters filters() {
        return new Filters(documents.stream().map(doc -> doc.chapter.grade).distinct().sorted().toList(),
                documents.stream().map(doc -> doc.chapter.subject).distinct().sorted(String.CASE_INSENSITIVE_ORDER).toList());
    }

    /** Lexical retrieval ranks only real matching chapters; no embeddings or network calls. */
    public List<Chapter> retrieve(String question, Integer grade, String subject, String curriculumId) {
        validateGrade(grade);
        AcademicAiPolicy.requireText(question, 4_000);
        if (subject != null && !subject.isBlank()) AcademicAiPolicy.requireText(subject, 120);
        if (curriculumId != null && curriculumId.length() > 180) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid curriculum identifier");
        Set<String> query = tokens(question);
        String chosen = curriculumId == null || curriculumId.isBlank() ? null : curriculumId;
        if (chosen != null) {
            Chapter chapter = get(chosen);
            if (!matchesScope(chapter, grade, subject)) return List.of();
            // A selected chapter is usable for explicit, generic learning prompts, not arbitrary unrelated requests.
            if (query.isEmpty() && question.toLowerCase(Locale.ROOT).matches("(?s).*(?:explain|summari[sz]e|study|notes|learn|practice|overview).*")) {
                return safeForAi(chapter) ? List.of(chapter) : List.of();
            }
        }
        if (query.isEmpty()) return List.of();
        List<Ranked> results = new ArrayList<>();
        for (Indexed doc : documents) {
            if (chosen != null && !chosen.equals(doc.chapter.id)) continue;
            if (!matchesScope(doc.chapter, grade, subject) || !safeForAi(doc.chapter)) continue;
            int hits = 0;
            double score = 0.0;
            for (String term : query) {
                int count = doc.terms.getOrDefault(term, 0);
                if (count == 0) continue;
                hits++;
                int df = documentFrequency.getOrDefault(term, 0);
                double idf = Math.log(1.0 + (documents.size() - df + 0.5) / (df + 0.5));
                double denominator = count + 1.4 * (0.25 + 0.75 * doc.length / averageLength);
                score += idf * count * 2.4 / denominator;
            }
            int minHits = query.size() >= 4 ? 2 : 1;
            if (hits >= minHits && score > 0.2) {
                results.add(new Ranked(doc, score * ((double) hits / query.size())));
            }
        }
        if (results.isEmpty()) return List.of();
        results.sort(Comparator.comparingDouble(Ranked::score).reversed().thenComparing(rank -> rank.document.chapter.id));
        double best = results.get(0).score;
        return results.stream().filter(rank -> rank.score >= best * 0.42).limit(3).map(rank -> rank.document.chapter).toList();
    }

    public String context(List<Chapter> chapters) {
        StringBuilder result = new StringBuilder();
        for (Chapter chapter : chapters) {
            String excerpt = excerpt(chapter);
            if (result.length() + excerpt.length() > 5_000) break;
            result.append(excerpt).append("\n\n");
        }
        return result.toString();
    }

    public String offlineExcerpt(List<Chapter> chapters) {
        if (chapters.isEmpty()) throw new com.learnova.exception.AcademicAiUnavailableException();
        // Return genuine curated material, not a guessed answer or an invented AI claim.
        return "AI is currently unavailable. Here is directly matching curated study material:\n\n" + excerpt(chapters.get(0));
    }

    public String sourceLines(List<Chapter> chapters) {
        if (chapters.isEmpty()) return "";
        return "\n\nStudy sources:\n" + chapters.stream().map(chapter -> "- Grade " + chapter.grade + " · " +
                chapter.subject + " · " + chapter.title + " [" + chapter.id + "]").collect(Collectors.joining("\n"));
    }

    private String excerpt(Chapter chapter) {
        return "Grade " + chapter.grade + " · " + chapter.subject + " · " + chapter.title + " [" + chapter.id + "]\n" +
                truncate(chapter.summary, 400) + "\n" + truncate(chapter.notes, 700);
    }

    private boolean matchingQuery(Indexed doc, String query) {
        String normalized = canonical(query);
        if (canonical(doc.chapter.title + " " + doc.chapter.subject + " " + doc.chapter.summary).contains(normalized)) return true;
        Set<String> terms = tokens(query);
        return !terms.isEmpty() && terms.stream().allMatch(doc.terms::containsKey);
    }

    private static boolean matchesScope(Chapter chapter, Integer grade, String subject) {
        if (grade != null && grade != chapter.grade) return false;
        if (subject == null || subject.isBlank()) return true;
        String filter = canonical(subject);
        String candidate = canonical(chapter.subject);
        if (candidate.equals(filter)) return true;
        // Broad science hints may refer to one of three school science subjects.
        return filter.equals("science") && Set.of("physics", "chemistry", "biology", "general science").contains(candidate)
                || filter.equals("math") && candidate.equals("mathematics");
    }

    private static void validateGrade(Integer grade) {
        if (grade != null && (grade < 1 || grade > 12)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Grade must be 1 through 12");
    }
    private static Chapter clean(InputChapter entry) {
        if (entry == null || entry.grade == null || entry.grade < 1 || entry.grade > 12 || entry.id == null
                || !entry.id.matches("[a-z0-9][a-z0-9-]{0,179}") || BOARD_LABEL.matcher(entry.id).find()) return null;
        String subject = cleanText(entry.subject, 120);
        String title = cleanText(entry.title, 220);
        String summary = cleanText(entry.summary, 1_600);
        String notes = cleanText(entry.notes, 8_000);
        if (subject.isBlank() || title.isBlank() || summary.isBlank() || notes.isBlank()) return null;
        return new Chapter(entry.id, entry.grade, subject, title, summary,
                cleanList(entry.concepts), notes, cleanList(entry.practice), cleanList(entry.keywords));
    }
    private static String cleanText(String value, int max) {
        if (value == null) return "";
        return truncate(BOARD_LABEL.matcher(value).replaceAll("").strip(), max);
    }
    private static List<String> cleanList(List<String> values) {
        if (values == null) return List.of();
        return values.stream().map(value -> cleanText(value, 600)).filter(value -> !value.isBlank()).distinct().limit(32).toList();
    }
    private static Chapter merge(Chapter first, Chapter second) {
        return new Chapter(first.id, first.grade, first.subject, first.title,
                first.summary.length() >= second.summary.length() ? first.summary : second.summary,
                union(first.concepts, second.concepts), first.notes.length() >= second.notes.length() ? first.notes : second.notes,
                union(first.practice, second.practice), union(first.keywords, second.keywords));
    }
    private static List<String> union(List<String> first, List<String> second) {
        LinkedHashSet<String> combined = new LinkedHashSet<>(first);
        combined.addAll(second);
        return combined.stream().limit(32).toList();
    }
    private static String truncate(String text, int max) { return text.length() <= max ? text : text.substring(0, max); }
    private static String canonical(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)
                .replaceAll("[^\\p{L}\\p{N}]+", " ").strip();
    }
    private static Set<String> tokens(String text) {
        Set<String> result = new LinkedHashSet<>();
        var matcher = WORD.matcher(canonical(text));
        while (matcher.find() && result.size() < 120) {
            String word = matcher.group();
            if (word.length() < 2 || STOP.contains(word) || word.chars().allMatch(Character::isDigit)) continue;
            if (word.length() > 4 && word.endsWith("ies")) word = word.substring(0, word.length() - 3) + "y";
            else if (word.length() > 4 && word.endsWith("s") && !word.endsWith("ss")) word = word.substring(0, word.length() - 1);
            result.add(word);
        }
        return result;
    }
    private static void addTerms(Map<String, Integer> terms, String text, int weight) {
        tokens(text).forEach(token -> terms.merge(token, weight, Integer::sum));
    }
    private static boolean safeForAi(Chapter chapter) {
        return AcademicAiPolicy.safeText(chapter.subject) && AcademicAiPolicy.safeText(chapter.title)
                && AcademicAiPolicy.safeText(chapter.summary) && AcademicAiPolicy.safeText(chapter.notes);
    }
}
