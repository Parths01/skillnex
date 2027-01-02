package com.learnova.controller;

import com.learnova.dto.AssignmentDtos.*;
import com.learnova.service.AssignmentService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assignments")
@SecurityRequirement(name = "bearerAuth")
public class AssignmentController {
    private final AssignmentService assignments;
    public AssignmentController(AssignmentService assignments) { this.assignments = assignments; }

    @GetMapping
    public SliceView<AssignmentView> list(Authentication actor, @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "30") int size) {
        return assignments.list(actor, page, size);
    }
    @GetMapping("/{id}")
    public AssignmentView get(Authentication actor, @PathVariable Long id) { return assignments.get(actor, id); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AssignmentView create(Authentication actor, @Valid @RequestBody CreateRequest request) {
        return assignments.create(actor, request);
    }
    @PutMapping("/{id}")
    public AssignmentView edit(Authentication actor, @PathVariable Long id, @Valid @RequestBody EditRequest request) {
        return assignments.edit(actor, id, request);
    }
    @PostMapping("/{id}/publish")
    public AssignmentView publish(Authentication actor, @PathVariable Long id) { return assignments.publish(actor, id); }

    @PostMapping("/{id}/submit")
    public SubmissionView submit(Authentication actor, @PathVariable Long id, @Valid @RequestBody SubmitRequest request) {
        return assignments.submit(actor, id, request);
    }

    @GetMapping("/{id}/submissions")
    public SliceView<SubmissionView> submissions(Authentication actor, @PathVariable Long id,
                                                   @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "30") int size) {
        return assignments.reviews(actor, id, page, size);
    }
    @PutMapping("/{id}/submissions/{submissionId}/grade")
    public SubmissionView grade(Authentication actor, @PathVariable Long id, @PathVariable Long submissionId,
                                @Valid @RequestBody GradeRequest request) {
        return assignments.grade(actor, id, submissionId, request);
    }
}
