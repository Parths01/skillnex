package com.learnova.service;

import com.learnova.exception.ResourceNotFoundException;
import com.learnova.model.ClassEntity;
import com.learnova.model.Enrollment;
import com.learnova.model.User;
import com.learnova.repository.ClassRepository;
import com.learnova.repository.EnrollmentRepository;
import com.learnova.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class ClassService {

    private final ClassRepository classRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;

    public ClassService(ClassRepository classRepository,
                        EnrollmentRepository enrollmentRepository,
                        UserRepository userRepository) {
        this.classRepository = classRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
    }

    public ClassEntity create(ClassEntity classEntity) {
        return classRepository.save(classEntity);
    }

    public List<ClassEntity> getAll() {
        return classRepository.findAll();
    }

    public Optional<ClassEntity> getById(Long id) {
        return classRepository.findById(id);
    }

    public Enrollment enrollStudent(Long studentId, Long classId) {
        if (!classRepository.existsById(classId)) throw new ResourceNotFoundException();
        User student = userRepository.findById(studentId).orElseThrow(ResourceNotFoundException::new);
        if (!"student".equalsIgnoreCase(student.getRole()) || !Boolean.TRUE.equals(student.getIsActive())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Enrollment requires an active student");
        }
        return enrollmentRepository.findByStudentIdAndClassId(studentId, classId)
                .orElseGet(() -> enrollmentRepository.save(
                        Enrollment.builder()
                                .studentId(studentId)
                                .classId(classId)
                                .build()
                ));
    }

    public List<Map<String, Object>> getClassStudents(Long classId) {
        List<Enrollment> enrollments = enrollmentRepository.findByClassId(classId);
        List<Map<String, Object>> students = new ArrayList<>();
        for (Enrollment e : enrollments) {
            userRepository.findById(e.getStudentId()).ifPresent(u -> {
                Map<String, Object> map = new HashMap<>();
                map.put("id", u.getId());
                map.put("fullName", u.getFullName());
                map.put("email", u.getEmail());
                map.put("role", u.getRole());
                map.put("enrolledAt", e.getEnrolledAt());
                students.add(map);
            });
        }
        return students;
    }
}
