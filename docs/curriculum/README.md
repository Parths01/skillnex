# Unified curriculum study library

The library is an adult-learning and revision resource spanning grades 1–12 and a limited higher-education computer-science starter collection. A student’s saved education profile sets the default grade or stage, recognized course, and explanation depth. Advanced coverage is limited to the actual included starter chapters, not a complete university syllabus. Study chapters use original explanations, examples and practice questions mapped to verified publicly available syllabus references. Board names are not part of the student-facing catalog or citations. Original sources are kept in `sourceRefs` and internal per-grade coverage documents for maintainers; do not serialize these fields to students.

## Scope and coverage

This is a unified curriculum, not an official board-specific textbook or a promise of examination-syllabus equivalence. Grade placement and selected subjects are reconciled into a shared learning progression. Consult the per-grade coverage documents for verified mappings and exclusions such as language-specific literary works, regional variants and specialist electives; add original content for missing curriculum units as verified requirements are identified.

## Data contract and deduplication

Each chapter has a stable ID, grade, canonical subject, chapter title, concise summary, concepts, notes, practice questions, search keywords and source references. The public API omits source references and board identity. One chapter per overlapping grade/subject learning concept; later grades may revisit a concept at increased depth. Run `python3 scripts/check_curriculum.py` before release to validate IDs, grade presence, duplicate titles/notes, required fields, board-label leakage and reference formats.

## Retrieval and AI

The backend retrieves from the curated public JSON library using bounded text relevance scoring, subject/grade/chapter filtering, and selected excerpts. RAG uses these snippets to ground study-only responses, returns real chapter citations, and respects active-assessment restrictions. When Gemini is unavailable, a relevant matched original chapter excerpt can be shown as a local retrieval result, explicitly distinguished from AI-generated explanation. No private learner records, teacher PDFs or answer keys are sent to Gemini. This retrieval path requires no external vector service, embedding billing or extra inference calls.

## Sources and ongoing updates

Keep specific source provenance in the per-grade coverage files, not the student-facing UI. Source links are references for mapping and should be checked before adding or updating content. The library contains educational summaries, not licensed textbook scans or reproductions.

## Initial validated release (2027-01-02)

**611 original chapter records, 19 subjects, 1223 practice questions.**

| Grade | Unique learning modules |
|---:|---:|
| 1 | 20 |
| 2 | 21 |
| 3 | 27 |
| 4 | 29 |
| 5 | 31 |
| 6 | 49 |
| 7 | 49 |
| 8 | 51 |
| 9 | 76 |
| 10 | 70 |
| 11 | 100 |
| 12 | 88 |

Coverage audits: [grades 1–5](grades-01-05-coverage.md), [grades 6–8](grades-06-08-coverage.md), [grades 9–10](grades-09-10-coverage.md), [grades 11–12](grades-11-12-coverage.md). These are concept-level resources, not exhaustive textbook crosswalks; regional electives, prescribed literary texts and exact current board-specific mappings remain subject to additional verification.

## Higher-education starter scope

Separate curated records use null grade, explicit UNDERGRADUATE or POSTGRADUATE stage, stable ug-/pg- chapter IDs, and canonical supported course tags. The public API exposes learning material and explanations but not internal source references. Browse by stage and course; do not equate these original topics with an exhaustive institutional syllabus. See the [higher-education coverage notes](higher-education-coverage.md). Combined inventory: 644 chapters and 1,289 practice questions (611 foundational chapters plus 33 advanced starter chapters).
