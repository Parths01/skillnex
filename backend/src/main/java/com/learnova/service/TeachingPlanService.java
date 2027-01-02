package com.learnova.service;

import com.learnova.dto.TeachingPlanRequest;
import com.learnova.exception.ResourceNotFoundException;
import com.learnova.model.TeachingPlan;
import com.learnova.model.User;
import com.learnova.repository.TeachingPlanRepository;
import com.learnova.repository.TopicRepository;
import com.learnova.repository.SubjectRepository;
import java.time.LocalDate;
import java.util.Objects;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class TeachingPlanService {
    private final TeachingPlanRepository plans;
    private final TopicRepository topics;
    private final SubjectRepository subjects;
    private final ResourceAuthorizationService auth;
    private final ClassService classes;

    public TeachingPlanService(TeachingPlanRepository plans, TopicRepository topics, SubjectRepository subjects,
                               ResourceAuthorizationService auth, ClassService classes) {
        this.plans = plans;
        this.topics = topics;
        this.subjects = subjects;
        this.auth = auth;
        this.classes = classes;
    }

    @Transactional(readOnly = true)
    public Page<TeachingPlan> list(Authentication authentication, Long classId, int page, int size) {
        User teacher = teacher(authentication);
        requireClass(teacher.getId(), classId);
        return plans.findAssignedPlans(teacher.getId(), classId, PageRequest.of(page, size,
                Sort.by(Sort.Order.asc("plannedDate"), Sort.Order.asc("id"))));
    }

    @Transactional
    public TeachingPlan create(Authentication authentication, TeachingPlanRequest request) {
        User teacher = teacher(authentication);
        TeachingPlan plan = new TeachingPlan();
        plan.setTeacherId(teacher.getId());
        apply(plan, teacher.getId(), request);
        return plans.save(plan);
    }

    @Transactional
    public TeachingPlan update(Authentication authentication, Long id, TeachingPlanRequest request) {
        User teacher = teacher(authentication);
        TeachingPlan plan = owned(teacher.getId(), id);
        if (!Objects.equals(plan.getClassId(), request.classId())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A plan cannot move to another class");
        }
        apply(plan, teacher.getId(), request);
        return plans.save(plan);
    }

    @Transactional
    public void delete(Authentication authentication, Long id) {
        User teacher = teacher(authentication);
        plans.delete(owned(teacher.getId(), id));
    }

    private TeachingPlan owned(Long teacherId, Long id) {
        TeachingPlan plan = plans.lockOwned(id, teacherId).orElseThrow(ResourceNotFoundException::new);
        requireClass(teacherId, plan.getClassId());
        return plan;
    }

    private User teacher(Authentication authentication) {
        User actor = auth.currentUser(authentication);
        if (!Boolean.TRUE.equals(actor.getIsActive()) || !"teacher".equalsIgnoreCase(actor.getRole())
                || authentication.getAuthorities().stream().noneMatch(a -> "ROLE_TEACHER".equals(a.getAuthority()))) {
            throw new AccessDeniedException("Teacher access required");
        }
        return actor;
    }

    private void requireClass(Long teacherId, Long classId) {
        if (classId == null || !classes.teacherAssigned(teacherId, classId)) {
            throw new AccessDeniedException("Class access denied");
        }
    }

    private void apply(TeachingPlan plan, Long teacherId, TeachingPlanRequest request) {
        requireClass(teacherId, request.classId());
        if (request.plannedDate().isBefore(LocalDate.of(1900, 1, 1))
                || request.plannedDate().isAfter(LocalDate.of(2100, 12, 31))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Plan date must be between 1900 and 2100");
        }
        if (request.topicId() != null) {
            boolean assigned = topics.findById(request.topicId()).filter(topic -> topic.getSubjectId() != null)
                    .flatMap(topic -> subjects.findById(topic.getSubjectId()))
                    .filter(subject -> Objects.equals(subject.getTeacherId(), teacherId)
                            && Objects.equals(subject.getClassId(), request.classId())).isPresent();
            if (!assigned) throw new AccessDeniedException("Topic access denied");
        }
        plan.setClassId(request.classId());
        plan.setTopicId(request.topicId());
        plan.setPlannedDate(request.plannedDate());
        plan.setTitle(request.title().trim());
        plan.setNotes(request.notes() == null ? "" : request.notes().trim());
        plan.setStatus(request.status());
    }
}
