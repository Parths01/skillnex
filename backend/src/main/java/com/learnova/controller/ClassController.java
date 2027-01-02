package com.learnova.controller;

import com.learnova.model.ClassEntity;
import com.learnova.model.Enrollment;
import com.learnova.model.User;
import com.learnova.dto.CreateClassRequest;
import com.learnova.dto.EnrollStudentRequest;
import com.learnova.service.ClassService;
import com.learnova.service.ResourceAuthorizationService;
import com.learnova.exception.ResourceNotFoundException;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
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
    public ResponseEntity<List<ClassEntity>> getAll(Authentication authentication) {
        if (hasRole(authentication, "ADMIN")) return ResponseEntity.ok(classService.getAll());
        User actor = activeActor(authentication);
        if (hasRole(authentication, "TEACHER") && "teacher".equalsIgnoreCase(actor.getRole())) {
            return ResponseEntity.ok(classService.getAssignedClasses(actor.getId()));
        }
        if (hasRole(authentication, "STUDENT") && "student".equalsIgnoreCase(actor.getRole())) {
            return ResponseEntity.ok(classService.getEnrolledClasses(actor.getId()));
        }
        throw new AccessDeniedException("Class access denied");
    }

    @GetMapping("/{id}")
    public ResponseEntity<ClassEntity> get(@PathVariable Long id, Authentication authentication) {
        ClassEntity entity = classService.getById(id).orElseThrow(ResourceNotFoundException::new);
        if (!hasRole(authentication, "ADMIN")) {
            User actor = activeActor(authentication);
            boolean assignedTeacher = hasRole(authentication, "TEACHER") && "teacher".equalsIgnoreCase(actor.getRole())
                    && classService.teacherAssigned(actor.getId(), id);
            boolean enrolledStudent = hasRole(authentication, "STUDENT") && "student".equalsIgnoreCase(actor.getRole())
                    && classService.studentEnrolled(actor.getId(), id);
            if (!assignedTeacher && !enrolledStudent) throw new AccessDeniedException("Class access denied");
        }
        return ResponseEntity.ok(entity);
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
        boolean admin = hasRole(authentication, "ADMIN");
        if (!admin) {
            User actor = activeActor(authentication);
            if (!hasRole(authentication, "TEACHER") || !"teacher".equalsIgnoreCase(actor.getRole())
                    || !classService.teacherAssigned(actor.getId(), id)) {
                throw new AccessDeniedException("Class roster access denied");
            }
        }
        return ResponseEntity.ok(classService.getClassStudents(id, admin));
    }

    private User activeActor(Authentication authentication) {
        User actor = authorizationService.currentUser(authentication);
        if (!Boolean.TRUE.equals(actor.getIsActive())) throw new AccessDeniedException("Inactive account");
        return actor;
    }

    private boolean hasRole(Authentication authentication, String role) {
        return authentication != null && authentication.isAuthenticated() && authentication.getAuthorities().stream()
                .anyMatch(authority -> ("ROLE_" + role).equals(authority.getAuthority()));
    }
}
