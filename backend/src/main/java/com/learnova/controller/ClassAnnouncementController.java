package com.learnova.controller;

import com.learnova.dto.ClassAnnouncementRequest;
import com.learnova.dto.ClassAnnouncementResponse;
import com.learnova.service.ClassAnnouncementService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/class-announcements")
@SecurityRequirement(name = "bearerAuth")
public class ClassAnnouncementController {
    private final ClassAnnouncementService service;
    public ClassAnnouncementController(ClassAnnouncementService service) { this.service = service; }

    @GetMapping("/classes")
    public List<ClassAnnouncementService.ClassOption> classes(Authentication authentication) {
        return service.classOptions(authentication);
    }

    @GetMapping
    public Page<ClassAnnouncementResponse> list(Authentication authentication,
            @RequestParam(required = false) Long classId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(authentication, classId, page, size);
    }

    @PostMapping
    public ClassAnnouncementResponse publish(Authentication authentication,
            @Valid @RequestBody ClassAnnouncementRequest request) {
        return service.publish(authentication, request);
    }

    @PutMapping("/{id}/withdraw")
    public ClassAnnouncementResponse withdraw(Authentication authentication, @PathVariable Long id) {
        return service.withdraw(authentication, id);
    }
}
