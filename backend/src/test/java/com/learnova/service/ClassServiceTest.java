package com.learnova.service;

import com.learnova.model.ClassEntity;
import com.learnova.model.Enrollment;
import com.learnova.model.User;
import com.learnova.repository.ClassRepository;
import com.learnova.repository.EnrollmentRepository;
import com.learnova.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ClassServiceTest {

    @Mock
    private ClassRepository classRepository;
    @Mock
    private EnrollmentRepository enrollmentRepository;
    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private ClassService classService;

    @Test
    void delegatesClassPersistenceAndLookups() {
        ClassEntity entity = ClassEntity.builder().id(1L).name("Grade 8").build();
        when(classRepository.save(entity)).thenReturn(entity);
        when(classRepository.findById(1L)).thenReturn(Optional.of(entity));
        when(classRepository.findAll()).thenReturn(List.of(entity));

        assertEquals(entity, classService.create(entity));
        assertEquals(entity, classService.getById(1L).orElseThrow());
        assertEquals(List.of(entity), classService.getAll());
    }

    @Test
    void enrollsOnlyWhenTheStudentIsNotAlreadyEnrolled() {
        when(classRepository.existsById(8L)).thenReturn(true);
        when(userRepository.findById(3L)).thenReturn(Optional.of(User.builder().role("student").build()));
        when(userRepository.findById(4L)).thenReturn(Optional.of(User.builder().role("student").build()));
        Enrollment existing = Enrollment.builder().studentId(3L).classId(8L).build();
        when(enrollmentRepository.findByStudentIdAndClassId(3L, 8L)).thenReturn(Optional.of(existing));

        assertEquals(existing, classService.enrollStudent(3L, 8L));
        verify(enrollmentRepository, never()).save(any());

        when(enrollmentRepository.findByStudentIdAndClassId(4L, 8L)).thenReturn(Optional.empty());
        when(enrollmentRepository.save(any(Enrollment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        Enrollment created = classService.enrollStudent(4L, 8L);

        assertEquals(4L, created.getStudentId());
        assertEquals(8L, created.getClassId());
        ArgumentCaptor<Enrollment> captor = ArgumentCaptor.forClass(Enrollment.class);
        verify(enrollmentRepository).save(captor.capture());
        assertEquals(created, captor.getValue());
    }

    @Test
    void rejectsEnrollmentIntoMissingClass() {
        when(classRepository.existsById(8L)).thenReturn(false);
        assertThrows(com.learnova.exception.ResourceNotFoundException.class, () -> classService.enrollStudent(3L, 8L));
        verify(enrollmentRepository, never()).save(any());
    }

    @Test
    void rejectsTeacherEnrollmentAsStudent() {
        when(classRepository.existsById(8L)).thenReturn(true);
        when(userRepository.findById(3L)).thenReturn(Optional.of(User.builder().role("teacher").build()));
        assertThrows(org.springframework.web.server.ResponseStatusException.class, () -> classService.enrollStudent(3L, 8L));
        verify(enrollmentRepository, never()).save(any());
    }

    @Test
    void returnsOnlyEnrolledStudentsThatStillExist() {
        Enrollment first = Enrollment.builder().studentId(1L).classId(9L).build();
        Enrollment missing = Enrollment.builder().studentId(2L).classId(9L).build();
        User student = User.builder().id(1L).fullName("Student One").email("one@example.test").role("student").build();
        when(enrollmentRepository.findByClassId(9L)).thenReturn(List.of(first, missing));
        when(userRepository.findById(1L)).thenReturn(Optional.of(student));
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        List<java.util.Map<String, Object>> students = classService.getClassStudents(9L);

        assertEquals(1, students.size());
        assertEquals("Student One", students.get(0).get("fullName"));
        assertEquals("one@example.test", students.get(0).get("email"));
        assertEquals("student", students.get(0).get("role"));
        verify(userRepository).findById(2L);
    }
}
