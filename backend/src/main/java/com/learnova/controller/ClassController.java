package com.learnova.controller;

import com.learnova.model.ClassEntity;
import com.learnova.model.Enrollment;
import com.learnova.service.ClassService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/classes")
public class ClassController {

    private final ClassService classService;

    public ClassController(ClassService classService) {
        this.classService = classService;
    }

    @PostMapping
    public ResponseEntity<ClassEntity> create(@RequestBody ClassEntity classEntity) {
        return ResponseEntity.ok(classService.create(classEntity));
    }

    @GetMapping("/school/{schoolId}")
    public ResponseEntity<List<ClassEntity>> getBySchool(@PathVariable Long schoolId) {
        return ResponseEntity.ok(classService.getBySchoolId(schoolId));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ClassEntity> get(@PathVariable Long id) {
        return classService.getById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/enroll")
    public ResponseEntity<Enrollment> enroll(@RequestBody Map<String, Object> body) {
        Long studentId = Long.valueOf(body.get("studentId").toString());
        Long classId = Long.valueOf(body.get("classId").toString());
        Long schoolId = Long.valueOf(body.get("schoolId").toString());
        return ResponseEntity.ok(classService.enrollStudent(studentId, classId, schoolId));
    }

    @GetMapping("/{id}/students")
    public ResponseEntity<List<Map<String, Object>>> getStudents(@PathVariable Long id) {
        return ResponseEntity.ok(classService.getClassStudents(id));
    }
}
