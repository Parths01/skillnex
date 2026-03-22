package com.learnova.controller;

import com.learnova.model.School;
import com.learnova.service.SchoolService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/schools")
public class SchoolController {

    private final SchoolService schoolService;

    public SchoolController(SchoolService schoolService) {
        this.schoolService = schoolService;
    }

    @PostMapping
    public ResponseEntity<School> register(@RequestBody School school) {
        return ResponseEntity.ok(schoolService.register(school));
    }

    @GetMapping("/{id}")
    public ResponseEntity<School> getSchool(@PathVariable UUID id) {
        return schoolService.getSchool(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<List<School>> getAllSchools() {
        return ResponseEntity.ok(schoolService.getAllSchools());
    }

    @PutMapping("/{id}")
    public ResponseEntity<School> updateSchool(@PathVariable UUID id, @RequestBody School school) {
        return ResponseEntity.ok(schoolService.update(id, school));
    }
}
