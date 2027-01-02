package com.learnova.service;

import com.learnova.dto.ClassAnnouncementRequest;
import com.learnova.dto.ClassAnnouncementResponse;
import com.learnova.exception.ResourceNotFoundException;
import com.learnova.model.ClassAnnouncement;
import com.learnova.model.ClassEntity;
import com.learnova.model.User;
import com.learnova.repository.ClassAnnouncementRepository;
import com.learnova.repository.ClassRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.*;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ClassAnnouncementService {
    private static final ZoneId DEADLINE_ZONE = ZoneId.of("Asia/Kolkata");
    private final ClassAnnouncementRepository announcements;
    private final ClassRepository classes;
    private final ClassService classService;
    private final ResourceAuthorizationService authorization;

    public ClassAnnouncementService(ClassAnnouncementRepository announcements, ClassRepository classes,
                                    ClassService classService, ResourceAuthorizationService authorization) {
        this.announcements = announcements;
        this.classes = classes;
        this.classService = classService;
        this.authorization = authorization;
    }

    public record ClassOption(Long id, String name) {}
    private record Actor(Long id, boolean teacher) {}

    public List<ClassOption> classOptions(Authentication authentication) {
        Actor actor = actor(authentication);
        List<ClassEntity> eligible = actor.teacher
                ? classService.getAssignedClasses(actor.id) : classService.getEnrolledClasses(actor.id);
        return eligible.stream().map(c -> new ClassOption(c.getId(), c.getName())).toList();
    }

    @Transactional(readOnly = true)
    public Page<ClassAnnouncementResponse> list(Authentication authentication, Long classId, int page, int size) {
        Actor actor = actor(authentication);
        if (page < 0 || page > 10_000 || size < 1 || size > 50)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid announcement page");
        if (classId != null) requireClass(actor, classId);
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "publishedAt", "id"));
        Long scopedClass = classId == null ? 0L : classId;
        Page<ClassAnnouncement> records = actor.teacher
                ? announcements.teacherClassNotices(actor.id, scopedClass, pageable)
                : announcements.studentClassNotices(actor.id, scopedClass, pageable);
        var classIds = records.getContent().stream().map(ClassAnnouncement::getClassId).distinct().toList();
        Map<Long, String> names = classes.findAllById(classIds).stream()
                .collect(Collectors.toMap(ClassEntity::getId, ClassEntity::getName));
        return records.map(a -> response(a, names.get(a.getClassId()), actor));
    }

    // No outer transaction: saveAndFlush uses its own repository transaction, so
    // a unique-key collision can be retried as a read after that transaction rolls back.
    public ClassAnnouncementResponse publish(Authentication authentication, ClassAnnouncementRequest request) {
        Actor actor = requireTeacher(authentication);
        if (request == null || request.classId() == null || request.classId() <= 0 || request.requestId() == null
                || request.title() == null || request.title().strip().isEmpty() || request.title().length() > 120
                || request.body() == null || request.body().strip().isEmpty() || request.body().length() > 2000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid announcement");
        }
        ClassEntity group = requireClass(actor, request.classId());
        String key = request.requestId().toString();
        String title = request.title().strip();
        String body = request.body().strip();
        Optional<ClassAnnouncement> existing = announcements.findByAuthorIdAndRequestKey(actor.id, key);
        if (existing.isPresent()) return identical(existing.get(), request.classId(), title, body, request.dueDate(), group.getName(), actor);

        LocalDate today = LocalDate.now(DEADLINE_ZONE);
        if (request.dueDate() != null && (request.dueDate().isBefore(today) || request.dueDate().isAfter(today.plusDays(365)))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Due date must be today or within the next 365 days (IST)");
        }
        var created = new ClassAnnouncement(request.classId(), actor.id, key, title, body, request.dueDate(), nowUtc());
        try {
            return response(announcements.saveAndFlush(created), group.getName(), actor);
        } catch (DataIntegrityViolationException conflict) {
            // A simultaneous retry should return the original notice, not publish a second one.
            var winner = announcements.findByAuthorIdAndRequestKey(actor.id, key).orElseThrow(() -> conflict);
            return identical(winner, request.classId(), title, body, request.dueDate(), group.getName(), actor);
        }
    }

    @Transactional
    public ClassAnnouncementResponse withdraw(Authentication authentication, Long id) {
        Actor actor = requireTeacher(authentication);
        ClassAnnouncement item = announcements.lockById(id).orElseThrow(ResourceNotFoundException::new);
        if (!Objects.equals(item.getAuthorId(), actor.id)) throw new AccessDeniedException("Only the publishing teacher may withdraw an announcement");
        ClassEntity group = requireClass(actor, item.getClassId());
        item.withdraw(nowUtc());
        return response(item, group.getName(), actor);
    }

    private ClassAnnouncementResponse identical(ClassAnnouncement item, Long classId, String title, String body,
                                                LocalDate deadline, String className, Actor actor) {
        if (!Objects.equals(item.getClassId(), classId) || !Objects.equals(item.getTitle(), title)
                || !Objects.equals(item.getBody(), body) || !Objects.equals(item.getDueDate(), deadline)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This publication request was already used for a different announcement");
        }
        return response(item, className, actor);
    }

    private Actor actor(Authentication authentication) {
        User user = authorization.currentUser(authentication);
        if (!Boolean.TRUE.equals(user.getIsActive()) || user.getId() == null)
            throw new AccessDeniedException("Inactive account");
        String role = user.getRole();
        boolean teacher = "teacher".equalsIgnoreCase(role) && hasRole(authentication, "TEACHER");
        boolean student = "student".equalsIgnoreCase(role) && hasRole(authentication, "STUDENT");
        if (!teacher && !student) throw new AccessDeniedException("Class announcements are only for teachers and learners");
        return new Actor(user.getId(), teacher);
    }
    private Actor requireTeacher(Authentication authentication) {
        Actor actor = actor(authentication);
        if (!actor.teacher) throw new AccessDeniedException("Only a teacher may publish or withdraw notices");
        return actor;
    }
    private boolean hasRole(Authentication authentication, String role) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> ("ROLE_" + role).equals(a.getAuthority()));
    }
    private ClassEntity requireClass(Actor actor, Long classId) {
        boolean allowed = actor.teacher ? classService.teacherAssigned(actor.id, classId)
                : classService.studentEnrolled(actor.id, classId);
        if (!allowed) throw new AccessDeniedException("Class announcement access denied");
        return classes.findById(classId).orElseThrow(ResourceNotFoundException::new);
    }
    private ClassAnnouncementResponse response(ClassAnnouncement item, String className, Actor actor) {
        LocalDate today = LocalDate.now(DEADLINE_ZONE);
        Long days = item.getDueDate() == null ? null : ChronoUnit.DAYS.between(today, item.getDueDate());
        String deadline = item.getWithdrawnAt() != null ? "WITHDRAWN" : days == null ? "NONE"
                : days < 0 ? "PAST_DUE" : days == 0 ? "DUE_TODAY" : "UPCOMING";
        return new ClassAnnouncementResponse(item.getId(), item.getClassId(), className, item.getTitle(),
                item.getBody(), item.getDueDate(), deadline, days, item.getPublishedAt().toInstant(ZoneOffset.UTC),
                item.getWithdrawnAt() == null ? null : item.getWithdrawnAt().toInstant(ZoneOffset.UTC),
                actor.teacher && item.getWithdrawnAt() == null && Objects.equals(actor.id, item.getAuthorId()));
    }
    private LocalDateTime nowUtc() { return LocalDateTime.now(ZoneOffset.UTC); }
}
