package com.learnova.controller;

import com.learnova.model.Subject;
import com.learnova.model.Topic;
import com.learnova.dto.CreateSubjectRequest;
import com.learnova.dto.CreateTopicRequest;
import com.learnova.dto.UpdateSubjectRequest;
import com.learnova.service.SubjectService;
import com.learnova.service.ResourceAuthorizationService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import jakarta.validation.Valid;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/subjects")
@SecurityRequirement(name = "bearerAuth")
public class SubjectController {
    private final SubjectService subjectService;
    private final ResourceAuthorizationService authorizationService;
    public SubjectController(SubjectService subjectService, ResourceAuthorizationService authorizationService) {
        this.subjectService = subjectService;
        this.authorizationService = authorizationService;
    }

    @PostMapping
    public ResponseEntity<Subject> create(
            @Valid @RequestBody CreateSubjectRequest request, Authentication authentication) {
        Subject subject = Subject.builder()
                .name(request.name())
                .description(request.description())
                .classId(request.classId())
                .teacherId(request.teacherId())
                .thumbnailUrl(request.thumbnailUrl())
                .build();
        if (authentication.getAuthorities().stream()
                .anyMatch(authority -> "ROLE_TEACHER".equals(authority.getAuthority()))) {
            if (request.classId() != null) authorizationService.requireClassStaff(authentication, request.classId());
            subject.setTeacherId(authorizationService.currentUser(authentication).getId());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(subjectService.create(subject));
    }

    @PutMapping("/{id}")
    public Subject edit(@PathVariable Long id, @Valid @RequestBody UpdateSubjectRequest request,
                        Authentication authentication) {
        authorizationService.requireSubjectStaff(authentication, id);
        return subjectService.edit(id, request.name(), request.description());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id, Authentication authentication) {
        authorizationService.requireSubjectStaff(authentication, id);
        subjectService.deleteUnusedSubject(id);
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}/topics/{topicId}")
    public Topic editTopic(@PathVariable Long id, @PathVariable Long topicId,
                           @Valid @RequestBody CreateTopicRequest request, Authentication authentication) {
        authorizationService.requireSubjectStaff(authentication, id);
        return subjectService.editTopic(id, topicId, request);
    }

    @DeleteMapping("/{id}/topics/{topicId}")
    public ResponseEntity<Void> deleteTopic(@PathVariable Long id, @PathVariable Long topicId, Authentication authentication) {
        authorizationService.requireSubjectStaff(authentication, id);
        subjectService.deleteUnusedTopic(id, topicId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<Subject>> getAll(Authentication authentication) {
        return ResponseEntity.ok(subjectService.getVisibleSubjects(authorizationService.currentUser(authentication), admin(authentication)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Subject> getById(@PathVariable Long id, Authentication authentication) {
        return ResponseEntity.ok(authorizationService.requireSubjectReader(authentication, id));
    }

    @GetMapping("/{id}/topics")
    public ResponseEntity<List<Topic>> getTopics(@PathVariable Long id, Authentication authentication) {
        authorizationService.requireSubjectReader(authentication, id);
        return ResponseEntity.ok(subjectService.getTopics(id));
    }

    private boolean admin(Authentication authentication) {
        return authentication.getAuthorities().stream().anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
    }

    @PostMapping("/{id}/topics")
    public ResponseEntity<Topic> addTopic(
            @PathVariable Long id, @Valid @RequestBody CreateTopicRequest request, Authentication authentication) {
        authorizationService.requireSubjectStaff(authentication, id);
        Topic topic = Topic.builder()
                .title(request.title())
                .description(request.description())
                .orderIndex(request.orderIndex())
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(subjectService.addTopic(id, topic));
    }
}
