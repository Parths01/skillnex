package com.learnova.controller;

import com.learnova.model.School;
import com.learnova.service.SchoolService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/schools")
public class SchoolController {
    private final SchoolService schoolService;
    public SchoolController(SchoolService schoolService) { this.schoolService = schoolService; }

    @PostMapping
    public ResponseEntity<School> create(@RequestBody School school) {
        return ResponseEntity.ok(schoolService.create(school));
    }

    @GetMapping
    public ResponseEntity<List<School>> getAll() {
        return ResponseEntity.ok(schoolService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<School> getById(@PathVariable Long id) {
        return schoolService.getById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}")
    public ResponseEntity<School> update(@PathVariable Long id, @RequestBody School school) {
        return schoolService.update(id, school).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }
}
