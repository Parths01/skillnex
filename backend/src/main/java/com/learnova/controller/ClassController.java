package com.learnova.controller;

import com.learnova.model.ClassEntity;
import com.learnova.model.Enrollment;
import com.learnova.dto.CreateClassRequest;
import com.learnova.dto.EnrollStudentRequest;
import com.learnova.service.ClassService;
import com.learnova.service.ResourceAuthorizationService;
import com.learnova.exception.ResourceNotFoundException;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/classes")
@SecurityRequirement(name = "bearerAuth")
public class ClassController {

    private final ClassService classService;
    private final ResourceAuthorizationService authorizationService;

    public ClassController(ClassService classService, ResourceAuthorizationService authorizationService) {
        this.classService = classService;
        this.authorizationService = authorizationService;
    }

    @PostMapping
    public ResponseEntity<ClassEntity> create(@Valid @RequestBody CreateClassRequest request) {
        ClassEntity classEntity = ClassEntity.builder()
                .name(request.name())
                .gradeLevel(request.gradeLevel())
                .academicYear(request.academicYear())
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(classService.create(classEntity));
    }

    @GetMapping
    public ResponseEntity<List<ClassEntity>> getAll() {
        return ResponseEntity.ok(classService.getAll());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ClassEntity> get(@PathVariable Long id) {
        return classService.getById(id)
                .map(ResponseEntity::ok)
                .orElseThrow(ResourceNotFoundException::new);
    }

    @PostMapping("/enroll")
    public ResponseEntity<Enrollment> enroll(@Valid @RequestBody EnrollStudentRequest request) {
        Enrollment enrollment = classService.enrollStudent(request.studentId(), request.classId());
        return ResponseEntity.status(HttpStatus.CREATED).body(enrollment);
    }

    @GetMapping("/{id}/students")
    public ResponseEntity<List<Map<String, Object>>> getStudents(
            @PathVariable Long id, Authentication authentication) {
        classService.getById(id).orElseThrow(ResourceNotFoundException::new);
        authorizationService.requireClassStaff(authentication, id);
        return ResponseEntity.ok(classService.getClassStudents(id));
    }
}
