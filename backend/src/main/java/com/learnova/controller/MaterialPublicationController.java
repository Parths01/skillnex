package com.learnova.controller;

import com.learnova.service.MaterialPublicationService;
import org.springframework.data.domain.Page;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@RequestMapping("/api/material-publications")
@SecurityRequirement(name = "bearerAuth")
public class MaterialPublicationController {
    private final MaterialPublicationService service;
    public MaterialPublicationController(MaterialPublicationService service) { this.service = service; }
    public record PublishRequest(String reviewDigest, boolean confirmed) {}

    @GetMapping("/teacher")
    public ResponseEntity<Page<MaterialPublicationService.TeacherSummary>> teacher(Authentication actor,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "24") int size) {
        return privateResponse(service.teacherList(actor, page, size));
    }

    @GetMapping("/teacher/{id}")
    public ResponseEntity<MaterialPublicationService.TeacherReview> review(Authentication actor, @PathVariable Long id) {
        return privateResponse(service.review(actor, id));
    }

    @PutMapping("/teacher/{id}")
    public ResponseEntity<MaterialPublicationService.TeacherReview> publish(Authentication actor, @PathVariable Long id,
                                                                            @RequestBody PublishRequest request) {
        return privateResponse(service.publish(actor, id, request.reviewDigest(), request.confirmed()));
    }

    @DeleteMapping("/teacher/{id}")
    public ResponseEntity<Void> unpublish(Authentication actor, @PathVariable Long id) {
        service.unpublish(actor, id);
        return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
    }

    @GetMapping("/student")
    public ResponseEntity<Page<MaterialPublicationService.StudentSummary>> student(Authentication actor,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "24") int size) {
        return privateResponse(service.studentList(actor, page, size));
    }

    @GetMapping("/student/{id}")
    public ResponseEntity<MaterialPublicationService.StudentDetail> detail(Authentication actor, @PathVariable Long id) {
        return privateResponse(service.studentDetail(actor, id));
    }

    private <T> ResponseEntity<T> privateResponse(T value) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(value);
    }
}
