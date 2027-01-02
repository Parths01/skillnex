package com.learnova.service;

import com.learnova.exception.ResourceNotFoundException;
import com.learnova.model.ClassEntity;
import com.learnova.model.Enrollment;
import com.learnova.model.User;
import com.learnova.model.Subject;
import com.learnova.repository.ClassRepository;
import com.learnova.repository.EnrollmentRepository;
import com.learnova.repository.UserRepository;
import com.learnova.repository.SubjectRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.*;

@Service
public class ClassService {

    private final ClassRepository classRepository;
    private final EnrollmentRepository enrollmentRepository;
    private final UserRepository userRepository;
    private final SubjectRepository subjectRepository;

    public ClassService(ClassRepository classRepository,
                        EnrollmentRepository enrollmentRepository,
                        UserRepository userRepository, SubjectRepository subjectRepository) {
        this.classRepository = classRepository;
        this.enrollmentRepository = enrollmentRepository;
        this.userRepository = userRepository;
        this.subjectRepository = subjectRepository;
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

    @Transactional(readOnly = true)
    public List<ClassEntity> getAssignedClasses(Long teacherId) {
        List<Long> ids = subjectRepository.findByTeacherId(teacherId).stream()
                .map(Subject::getClassId).filter(Objects::nonNull).distinct().toList();
        return sortedClasses(classRepository.findAllById(ids));
    }

    @Transactional(readOnly = true)
    public List<ClassEntity> getEnrolledClasses(Long studentId) {
        List<Long> ids = enrollmentRepository.findByStudentId(studentId).stream()
                .map(Enrollment::getClassId).filter(Objects::nonNull).distinct().toList();
        return sortedClasses(classRepository.findAllById(ids));
    }

    private List<ClassEntity> sortedClasses(List<ClassEntity> classes) {
        return classes.stream().sorted(Comparator.comparing(ClassEntity::getName, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(ClassEntity::getId)).toList();
    }

    public boolean teacherAssigned(Long teacherId, Long classId) {
        return subjectRepository.findByClassId(classId).stream()
                .anyMatch(subject -> Objects.equals(teacherId, subject.getTeacherId()));
    }

    public boolean studentEnrolled(Long studentId, Long classId) {
        return enrollmentRepository.existsByStudentIdAndClassId(studentId, classId);
    }

    @Transactional
    public Enrollment enrollStudent(Long studentId, Long classId) {
        // Lock the existing class even before its first enrollment exists; repeat requests are idempotent.
        classRepository.findByIdForUpdate(classId).orElseThrow(ResourceNotFoundException::new);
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

    /** Administrator roster may include contact details; teacher roster needs only name/status and enrollment. */
    public List<Map<String, Object>> getClassStudents(Long classId) {
        return getClassStudents(classId, true);
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> getClassStudents(Long classId, boolean includeContact) {
        List<Enrollment> enrollments = enrollmentRepository.findByClassId(classId);
        Map<Long, User> byId = new HashMap<>();
        userRepository.findAllById(enrollments.stream().map(Enrollment::getStudentId).distinct().toList())
                .stream().filter(u -> "student".equalsIgnoreCase(u.getRole())).forEach(u -> byId.put(u.getId(), u));
        List<Map<String, Object>> students = new ArrayList<>();
        for (Enrollment enrollment : enrollments) {
            User user = byId.get(enrollment.getStudentId());
            if (user == null) continue;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", user.getId());
            row.put("fullName", user.getFullName());
            if (includeContact) row.put("email", user.getEmail());
            row.put("role", user.getRole());
            row.put("isActive", Boolean.TRUE.equals(user.getIsActive()));
            row.put("enrolledAt", enrollment.getEnrolledAt());
            students.add(row);
        }
        students.sort(Comparator.<Map<String,Object>, String>comparing(row -> Objects.toString(row.get("fullName"), ""), String.CASE_INSENSITIVE_ORDER)
                .thenComparing(row -> (Long) row.get("id")));
        return students;
    }
}
