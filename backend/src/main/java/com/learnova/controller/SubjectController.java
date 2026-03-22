package com.learnova.controller;

import com.learnova.model.Subject;
import com.learnova.model.Topic;
import com.learnova.service.SubjectService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/subjects")
public class SubjectController {

    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @GetMapping
    public ResponseEntity<List<Subject>> getAllSubjects() {
        return ResponseEntity.ok(subjectService.getAllSubjects());
    }

    @PostMapping
    public ResponseEntity<Subject> createSubject(@RequestBody Subject subject) {
        return ResponseEntity.ok(subjectService.createSubject(subject));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Subject> getSubject(@PathVariable UUID id) {
        return subjectService.getSubject(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{id}/topics")
    public ResponseEntity<List<Topic>> getTopics(@PathVariable UUID id) {
        return ResponseEntity.ok(subjectService.getTopics(id));
    }

    @PostMapping("/{id}/topics")
    public ResponseEntity<Topic> addTopic(@PathVariable UUID id, @RequestBody Topic topic) {
        return ResponseEntity.ok(subjectService.addTopic(id, topic));
    }
}
