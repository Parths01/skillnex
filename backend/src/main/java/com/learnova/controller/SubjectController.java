package com.learnova.controller;

import com.learnova.model.Subject;
import com.learnova.model.Topic;
import com.learnova.dto.CreateSubjectRequest;
import com.learnova.dto.CreateTopicRequest;
import com.learnova.exception.ResourceNotFoundException;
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
            subject.setTeacherId(authorizationService.currentUser(authentication).getId());
        }
        return ResponseEntity.status(HttpStatus.CREATED).body(subjectService.create(subject));
    }

    @GetMapping
    public ResponseEntity<List<Subject>> getAll() {
        return ResponseEntity.ok(subjectService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Subject> getById(@PathVariable Long id) {
        return subjectService.getById(id).map(ResponseEntity::ok).orElseThrow(ResourceNotFoundException::new);
    }

    @GetMapping("/{id}/topics")
    public ResponseEntity<List<Topic>> getTopics(@PathVariable Long id) {
        return ResponseEntity.ok(subjectService.getTopics(id));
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
