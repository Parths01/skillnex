package com.learnova.controller;

import com.learnova.model.Subject;
import com.learnova.model.Topic;
import com.learnova.service.SubjectService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/subjects")
public class SubjectController {
    private final SubjectService subjectService;
    public SubjectController(SubjectService subjectService) { this.subjectService = subjectService; }

    @PostMapping
    public ResponseEntity<Subject> create(@RequestBody Subject subject) {
        return ResponseEntity.ok(subjectService.create(subject));
    }

    @GetMapping
    public ResponseEntity<List<Subject>> getAll() {
        return ResponseEntity.ok(subjectService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<Subject> getById(@PathVariable Long id) {
        return subjectService.getById(id).map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/topics")
    public ResponseEntity<List<Topic>> getTopics(@PathVariable Long id) {
        return ResponseEntity.ok(subjectService.getTopics(id));
    }

    @PostMapping("/{id}/topics")
    public ResponseEntity<Topic> addTopic(@PathVariable Long id, @RequestBody Topic topic) {
        return ResponseEntity.ok(subjectService.addTopic(id, topic));
    }
}
