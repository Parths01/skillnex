package com.learnova.service;

import com.learnova.model.Assignment;
import com.learnova.model.ClassEntity;
import com.learnova.model.Subject;
import com.learnova.model.User;
import com.learnova.repository.AssignmentRepository;
import com.learnova.repository.ClassRepository;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.time.LocalDateTime;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class SubjectAssignmentDependencyTest {
    @Autowired SubjectService service;
    @Autowired UserRepository users;
    @Autowired ClassRepository classes;
    @Autowired SubjectRepository subjects;
    @Autowired AssignmentRepository assignments;

    @Test
    void refusesToDeleteSubjectWithExistingHomeworkEvenWithoutOtherDependencies() {
        var teacher = users.save(User.builder().email(UUID.randomUUID() + "@example.test")
                .fullName("Synthetic teacher").role("teacher").isActive(true).passwordHash("test").build());
        var group = classes.save(ClassEntity.builder().name("Homework class").build());
        var subject = subjects.save(Subject.builder().name("Homework subject")
                .teacherId(teacher.getId()).classId(group.getId()).build());
        assignments.saveAndFlush(new Assignment(teacher.getId(), group.getId(), subject.getId(),
                "Revision", "Explain a concept.", LocalDateTime.now().plusDays(2), 10));
        var conflict = assertThrows(ResponseStatusException.class, () -> service.deleteUnusedSubject(subject.getId()));
        assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());
        assertTrue(subjects.existsById(subject.getId()));
    }
}
