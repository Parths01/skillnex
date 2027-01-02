package com.learnova.service;

import com.learnova.dto.AssignmentDtos.*;
import com.learnova.exception.ResourceNotFoundException;
import com.learnova.model.*;
import com.learnova.repository.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Slice;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class AssignmentService {
    private final AssignmentRepository assignments;
    private final AssignmentSubmissionRepository submissions;
    private final SubjectRepository subjects;
    private final ClassRepository classes;
    private final EnrollmentRepository enrollments;
    private final UserRepository users;
    private final ResourceAuthorizationService authorization;

    public AssignmentService(AssignmentRepository assignments, AssignmentSubmissionRepository submissions,
                             SubjectRepository subjects, ClassRepository classes, EnrollmentRepository enrollments,
                             UserRepository users, ResourceAuthorizationService authorization) {
        this.assignments = assignments;
        this.submissions = submissions;
        this.subjects = subjects;
        this.classes = classes;
        this.enrollments = enrollments;
        this.users = users;
        this.authorization = authorization;
    }

    @Transactional(readOnly = true)
    public SliceView<AssignmentView> list(Authentication authentication, int page, int size) {
        User actor = actor(authentication);
        PageRequest paging = paging(page, size);
        boolean teacher = "teacher".equalsIgnoreCase(actor.getRole());
        Slice<Assignment> slice;
        if (teacher) {
            slice = assignments.findTeacherAssignments(actor.getId(), paging);
        } else {
            List<Long> classIds = enrollments.findByStudentId(actor.getId()).stream().map(Enrollment::getClassId).distinct().toList();
            if (classIds.isEmpty()) return new SliceView<>(List.of(), page, size, false);
            slice = assignments.findEnrolledAssignments(classIds, paging);
        }
        return new SliceView<>(slice.getContent().stream().map(a -> view(a, actor, teacher)).toList(), page, size, slice.hasNext());
    }

    @Transactional(readOnly = true)
    public AssignmentView get(Authentication authentication, Long id) {
        User actor = actor(authentication);
        Assignment assignment = assignments.findById(id).orElseThrow(ResourceNotFoundException::new);
        boolean teacher = "teacher".equalsIgnoreCase(actor.getRole());
        if (teacher) requireTeacherOwner(actor, assignment, false);
        else requireStudentAccess(actor, assignment, false);
        return view(assignment, actor, teacher);
    }

    @Transactional
    public AssignmentView create(Authentication authentication, CreateRequest request) {
        User teacher = requireRole(authentication, "teacher");
        Subject subject = subjects.lockById(request.subjectId()).orElseThrow(ResourceNotFoundException::new);
        if (!Objects.equals(subject.getTeacherId(), teacher.getId()) || !Objects.equals(subject.getClassId(), request.classId())) {
            throw denied();
        }
        classes.findById(request.classId()).orElseThrow(ResourceNotFoundException::new);
        LocalDateTime due = validDue(request.dueAt());
        Assignment assignment = new Assignment(teacher.getId(), request.classId(), request.subjectId(), request.title().strip(),
                request.instructions().strip(), due, request.maxMarks());
        return view(assignments.saveAndFlush(assignment), teacher, true);
    }

    @Transactional
    public AssignmentView edit(Authentication authentication, Long id, EditRequest request) {
        User teacher = requireRole(authentication, "teacher");
        Assignment assignment = locked(id);
        requireTeacherOwner(teacher, assignment, true);
        if (!"DRAFT".equals(assignment.getStatus())) throw conflict("Published homework cannot be edited");
        assignment.edit(request.title().strip(), request.instructions().strip(), validDue(request.dueAt()), request.maxMarks());
        return view(assignments.saveAndFlush(assignment), teacher, true);
    }

    @Transactional
    public AssignmentView publish(Authentication authentication, Long id) {
        User teacher = requireRole(authentication, "teacher");
        Assignment assignment = locked(id);
        requireTeacherOwner(teacher, assignment, true);
        if ("PUBLISHED".equals(assignment.getStatus())) return view(assignment, teacher, true);
        LocalDateTime now = now();
        if (!assignment.getDueAt().isAfter(now)) throw conflict("Set a future due date before publishing");
        assignment.publish(now);
        return view(assignments.saveAndFlush(assignment), teacher, true);
    }

    @Transactional
    public SubmissionView submit(Authentication authentication, Long assignmentId, SubmitRequest request) {
        User student = requireRole(authentication, "student");
        Assignment assignment = locked(assignmentId);
        requireStudentAccess(student, assignment, true);
        String text = request.text().strip();
        Optional<AssignmentSubmission> previous = submissions.findByAssignmentIdAndStudentId(assignmentId, student.getId());
        // Same-text transport retry is idempotent, even after a deadline. It never overwrites a final submission.
        if (previous.isPresent()) {
            AssignmentSubmission existing = previous.get();
            if (existing.getText().equals(text)) return studentSubmission(existing);
            throw conflict("Homework already submitted");
        }
        LocalDateTime now = now();
        if (!now.isBefore(assignment.getDueAt())) throw conflict("Homework submission deadline has passed");
        AssignmentSubmission created = submissions.saveAndFlush(new AssignmentSubmission(assignmentId, student.getId(), text, now));
        return studentSubmission(created);
    }

    @Transactional(readOnly = true)
    public SliceView<SubmissionView> reviews(Authentication authentication, Long assignmentId, int page, int size) {
        User teacher = requireRole(authentication, "teacher");
        Assignment assignment = assignments.findById(assignmentId).orElseThrow(ResourceNotFoundException::new);
        requireTeacherOwner(teacher, assignment, false);
        Slice<AssignmentSubmission> slice = submissions.findActiveEnrolledSubmissions(assignmentId, assignment.getClassId(), paging(page, size));
        return new SliceView<>(slice.getContent().stream().map(this::teacherSubmission).toList(), page, size, slice.hasNext());
    }

    @Transactional
    public SubmissionView grade(Authentication authentication, Long assignmentId, Long submissionId, GradeRequest request) {
        User teacher = requireRole(authentication, "teacher");
        Assignment assignment = locked(assignmentId);
        requireTeacherOwner(teacher, assignment, true);
        AssignmentSubmission submission = submissions.findByIdAndAssignmentId(submissionId, assignmentId)
                .orElseThrow(ResourceNotFoundException::new);
        if (!enrollments.existsByStudentIdAndClassId(submission.getStudentId(), assignment.getClassId())
                || users.findById(submission.getStudentId()).filter(student -> "student".equalsIgnoreCase(student.getRole())
                        && Boolean.TRUE.equals(student.getIsActive())).isEmpty()) throw denied();
        if (request.score() > assignment.getMaxMarks()) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Marks exceed assignment maximum");
        String feedback = request.feedback() == null || request.feedback().isBlank() ? null : request.feedback().strip();
        if (Objects.equals(submission.getScore(), request.score()) && Objects.equals(submission.getFeedback(), feedback)
                && submission.getGradedAt() != null) return teacherSubmission(submission);
        submission.grade(request.score(), feedback, now());
        return teacherSubmission(submissions.saveAndFlush(submission));
    }

    private User actor(Authentication authentication) {
        User user = authorization.currentUser(authentication);
        if (!Boolean.TRUE.equals(user.getIsActive())) throw denied();
        if (hasRole(authentication, "TEACHER") && "teacher".equalsIgnoreCase(user.getRole())
                || hasRole(authentication, "STUDENT") && "student".equalsIgnoreCase(user.getRole())) return user;
        throw denied();
    }

    private User requireRole(Authentication authentication, String role) {
        User user = actor(authentication);
        if (!role.equalsIgnoreCase(user.getRole())) throw denied();
        return user;
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(authority -> ("ROLE_" + role).equals(authority.getAuthority()));
    }

    private void requireTeacherOwner(User teacher, Assignment assignment, boolean lock) {
        if (!Objects.equals(teacher.getId(), assignment.getTeacherId()) || !currentAssignment(assignment, lock)) throw denied();
    }

    private void requireStudentAccess(User student, Assignment assignment, boolean lock) {
        if (!"PUBLISHED".equals(assignment.getStatus()) || !currentAssignment(assignment, lock)
                || !enrollments.existsByStudentIdAndClassId(student.getId(), assignment.getClassId())) throw denied();
    }
    private boolean currentAssignment(Assignment assignment, boolean lock) {
        Optional<Subject> subject = lock ? subjects.lockById(assignment.getSubjectId()) : subjects.findById(assignment.getSubjectId());
        return subject.filter(value -> Objects.equals(value.getTeacherId(), assignment.getTeacherId())
                        && Objects.equals(value.getClassId(), assignment.getClassId())).isPresent()
                && users.findById(assignment.getTeacherId()).filter(teacher -> "teacher".equalsIgnoreCase(teacher.getRole())
                        && Boolean.TRUE.equals(teacher.getIsActive())).isPresent();
    }
    private Assignment locked(Long id) { return assignments.findByIdForUpdate(id).orElseThrow(ResourceNotFoundException::new); }
    private AccessDeniedException denied() { return new AccessDeniedException("Homework access denied"); }
    private ResponseStatusException conflict(String message) { return new ResponseStatusException(HttpStatus.CONFLICT, message); }
    private LocalDateTime now() { return LocalDateTime.now(ZoneOffset.UTC); }
    private LocalDateTime validDue(Instant due) {
        Instant now = Instant.now();
        if (due == null || !due.isAfter(now) || due.isAfter(now.plus(366, ChronoUnit.DAYS))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Homework due date must be within the next year");
        }
        return LocalDateTime.ofInstant(due, ZoneOffset.UTC);
    }
    private PageRequest paging(int page, int size) {
        if (page < 0 || page > 10000 || size < 1 || size > 100) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid homework page");
        return PageRequest.of(page, size);
    }

    private AssignmentView view(Assignment a, User actor, boolean teacher) {
        String className = classes.findById(a.getClassId()).map(ClassEntity::getName).orElse("Class unavailable");
        String subjectName = subjects.findById(a.getSubjectId()).map(Subject::getName).orElse("Subject unavailable");
        return new AssignmentView(a.getId(), a.getClassId(), className, a.getSubjectId(), subjectName,
                a.getTitle(), a.getInstructions(), instant(a.getDueAt()), a.getMaxMarks(), a.getStatus(),
                instant(a.getCreatedAt()), instant(a.getPublishedAt()),
                teacher ? submissions.countActiveEnrolledSubmissions(a.getId(), a.getClassId()) : null,
                teacher ? null : submissions.findByAssignmentIdAndStudentId(a.getId(), actor.getId()).map(this::studentSubmission).orElse(null));
    }
    private SubmissionView studentSubmission(AssignmentSubmission s) {
        return new SubmissionView(s.getId(), null, null, s.getText(), instant(s.getSubmittedAt()),
                s.getScore(), s.getFeedback(), instant(s.getGradedAt()));
    }
    private SubmissionView teacherSubmission(AssignmentSubmission s) {
        String name = users.findById(s.getStudentId()).map(User::getFullName).orElse(null);
        return new SubmissionView(s.getId(), s.getStudentId(), name, s.getText(), instant(s.getSubmittedAt()),
                s.getScore(), s.getFeedback(), instant(s.getGradedAt()));
    }
    private Instant instant(LocalDateTime date) { return date == null ? null : date.toInstant(ZoneOffset.UTC); }
}
