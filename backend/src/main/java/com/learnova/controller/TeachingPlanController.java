package com.learnova.controller;

import com.learnova.dto.TeachingPlanRequest;
import com.learnova.model.TeachingPlan;
import com.learnova.service.TeachingPlanService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/teacher/plans")
public class TeachingPlanController {
    private final TeachingPlanService service;
    public TeachingPlanController(TeachingPlanService service) { this.service = service; }

    @GetMapping
    public Page<TeachingPlan> list(Authentication authentication, @RequestParam Long classId,
                                  @RequestParam(defaultValue = "0") int page,
                                  @RequestParam(defaultValue = "20") int size) {
        if (page < 0 || page > 100000 || size < 1 || size > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid page or size");
        }
        return service.list(authentication, classId, page, size);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TeachingPlan create(Authentication authentication, @Valid @RequestBody TeachingPlanRequest request) {
        return service.create(authentication, request);
    }

    @PutMapping("/{id}")
    public TeachingPlan edit(Authentication authentication, @PathVariable Long id, @Valid @RequestBody TeachingPlanRequest request) {
        return service.update(authentication, id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void remove(Authentication authentication, @PathVariable Long id) { service.delete(authentication, id); }
}
