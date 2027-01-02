package com.learnova.controller;

import com.learnova.service.CurriculumService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/curriculum")
@SecurityRequirement(name = "bearerAuth")
public class CurriculumController {
    private final CurriculumService curriculum;
    public CurriculumController(CurriculumService curriculum) { this.curriculum = curriculum; }

    @GetMapping
    public CurriculumService.CatalogPage list(
            @RequestParam(required = false) Integer grade, @RequestParam(required = false) String stage,
            @RequestParam(required = false) String course, @RequestParam(required = false) String subject,
            @RequestParam(required = false, name = "q") String query,
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "48") int size) {
        return curriculum.list(grade, stage, course, subject, query, page, size);
    }

    @GetMapping("/filters")
    public CurriculumService.Filters filters() { return curriculum.filters(); }

    @GetMapping("/{id}")
    public CurriculumService.Chapter get(@PathVariable String id) { return curriculum.get(id); }
}
