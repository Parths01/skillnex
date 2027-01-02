package com.learnova.service;

import com.learnova.exception.ResourceNotFoundException;
import com.learnova.model.MaterialPublication;
import com.learnova.model.Subject;
import com.learnova.model.SubjectMaterial;
import com.learnova.repository.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.Objects;

@Service
public class MaterialPublicationService {
    private final PublicationSourceRepository sources;
    private final MaterialPublicationRepository publications;
    private final SubjectRepository subjects;
    private final SubjectMaterialRepository materials;
    private final ClassRepository classes;
    private final ResourceAuthorizationService authorization;

    public MaterialPublicationService(PublicationSourceRepository sources, MaterialPublicationRepository publications,
                                      SubjectRepository subjects, SubjectMaterialRepository materials,
                                      ClassRepository classes, ResourceAuthorizationService authorization) {
        this.sources = sources;
        this.publications = publications;
        this.subjects = subjects;
        this.materials = materials;
        this.classes = classes;
        this.authorization = authorization;
    }

    public record TeacherSummary(Long materialId, Long subjectId, String subjectName, String className,
                                 String title, String format, String publishedTitle, Instant publishedAt) {}
    public record TeacherReview(Long materialId, Long subjectId, String subjectName, String className,
                                String title, String content, String format, String reviewDigest,
                                String publishedTitle, Instant publishedAt, boolean publishedMatchesDraft) {}
    public record StudentSummary(Long materialId, String title, String subjectName, String className,
                                 String format, Instant publishedAt) {}
    public record StudentDetail(Long materialId, String title, String subjectName, String className,
                                String format, Instant publishedAt, String content) {}
    private record Source(SubjectMaterial material, Subject subject, String className, String format, String digest) {}

    @Transactional(readOnly = true)
    public Page<TeacherSummary> teacherList(Authentication actor, int page, int size) {
        Long teacher = actorId(actor, "TEACHER");
        return sources.drafts(teacher, page(page, size)).map(row -> new TeacherSummary(row.getMaterialId(),
                row.getSubjectId(), row.getSubjectName(), row.getClassName(), row.getTitle(),
                SubjectMaterial.TEXT_NOTE_FILENAME.equals(row.getFileName()) ? "NOTE" : "PDF_TEXT",
                row.getPublishedTitle(), instant(row.getPublishedAt())));
    }

    @Transactional(readOnly = true)
    public TeacherReview review(Authentication actor, Long materialId) {
        Long teacher = actorId(actor, "TEACHER");
        Source source = source(teacher, materialId, false);
        return review(source);
    }

    @Transactional
    public TeacherReview publish(Authentication actor, Long materialId, String reviewDigest, boolean confirmed) {
        Long teacher = actorId(actor, "TEACHER");
        if (!confirmed || reviewDigest == null || !reviewDigest.matches("[a-f0-9]{64}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Review and confirm the exact material before publishing");
        }
        Source source = source(teacher, materialId, true);
        if (!source.digest.equals(reviewDigest)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The private draft changed. Review it again.");
        }
        var current = publications.findById(materialId).orElse(null);
        if (current != null && source.digest.equals(current.getReviewDigest())) return review(source);
        var now = LocalDateTime.now(ZoneOffset.UTC);
        if (current == null) {
            publications.save(new MaterialPublication(materialId, source.subject.getId(), source.subject.getClassId(), teacher,
                    source.material.getTitle(), source.material.getExtractedText(), source.format, source.digest, now));
        } else {
            current.replace(source.subject.getId(), source.subject.getClassId(), teacher,
                    source.material.getTitle(), source.material.getExtractedText(), source.format, source.digest, now);
            publications.save(current);
        }
        return review(source);
    }

    @Transactional
    public void unpublish(Authentication actor, Long materialId) {
        Long teacher = actorId(actor, "TEACHER");
        source(teacher, materialId, true);
        publications.deleteById(materialId);
    }

    @Transactional(readOnly = true)
    public Page<StudentSummary> studentList(Authentication actor, int page, int size) {
        Long student = actorId(actor, "STUDENT");
        return publications.visibleTo(student, page(page, size)).map(row -> new StudentSummary(row.getMaterialId(),
                row.getTitle(), row.getSubjectName(), row.getClassName(), row.getFormat(), instant(row.getPublishedAt())));
    }

    @Transactional(readOnly = true)
    public StudentDetail studentDetail(Authentication actor, Long materialId) {
        Long student = actorId(actor, "STUDENT");
        var row = publications.visibleDetail(student, materialId).orElseThrow(ResourceNotFoundException::new);
        return new StudentDetail(row.getMaterialId(), row.getTitle(), row.getSubjectName(), row.getClassName(),
                row.getFormat(), instant(row.getPublishedAt()), row.getContent());
    }

    private TeacherReview review(Source source) {
        var current = publications.findById(source.material.getId())
                .filter(p -> Objects.equals(p.getClassId(), source.subject.getClassId())
                        && Objects.equals(p.getTeacherId(), source.subject.getTeacherId())).orElse(null);
        return new TeacherReview(source.material.getId(), source.subject.getId(), source.subject.getName(), source.className,
                source.material.getTitle(), source.material.getExtractedText(), source.format, source.digest,
                current == null ? null : current.getTitle(), current == null ? null : instant(current.getPublishedAt()),
                current != null && source.digest.equals(current.getReviewDigest()));
    }

    private Source source(Long teacher, Long id, boolean lock) {
        // Only the assigned uploading teacher can approve a private draft.
        var material = (lock ? sources.lockSource(id) : materials.findById(id))
                .orElseThrow(ResourceNotFoundException::new);
        var subject = (lock ? subjects.lockById(material.getSubjectId()) : subjects.findById(material.getSubjectId()))
                .orElseThrow(ResourceNotFoundException::new);
        if (!teacher.equals(subject.getTeacherId()) || !teacher.equals(material.getUploadedBy()) || subject.getClassId() == null) {
            throw new AccessDeniedException("Access denied");
        }
        var cls = classes.findById(subject.getClassId()).orElseThrow(ResourceNotFoundException::new);
        if (material.getExtractedText() == null || material.getExtractedText().isBlank()
                || material.getExtractedText().length() > 120_000 || material.getTitle() == null || material.getTitle().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Draft must contain readable text and a title");
        }
        String format = material.isTextNote() ? "NOTE" : "PDF_TEXT";
        return new Source(material, subject, cls.getName(), format, digest(material, subject, cls.getName(), format));
    }

    private String digest(SubjectMaterial material, Subject subject, String className, String format) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            // Length-prefixed values prevent concatenation ambiguities and include the reviewed audience.
            for (Object value : new Object[]{material.getId(), subject.getId(), subject.getClassId(), subject.getTeacherId(),
                    subject.getName(), className, format, material.getTitle(), material.getExtractedText()}) {
                byte[] data = String.valueOf(value).getBytes(StandardCharsets.UTF_8);
                digest.update(java.nio.ByteBuffer.allocate(4).putInt(data.length).array());
                digest.update(data);
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    private Long actorId(Authentication actor, String role) {
        if (actor == null || actor.getAuthorities().stream().noneMatch(a -> ("ROLE_" + role).equals(a.getAuthority()))) {
            throw new AccessDeniedException("Access denied");
        }
        return authorization.currentUser(actor).getId();
    }

    private PageRequest page(int page, int size) {
        if (page < 0 || page > 1000 || size < 1 || size > 60)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid material page");
        return PageRequest.of(page, size);
    }

    private Instant instant(LocalDateTime value) { return value == null ? null : value.toInstant(ZoneOffset.UTC); }
}
