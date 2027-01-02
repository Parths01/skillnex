package com.learnova.service;

import com.learnova.model.ClassEntity;
import com.learnova.model.Enrollment;
import com.learnova.model.User;
import com.learnova.repository.ClassRepository;
import com.learnova.repository.EnrollmentRepository;
import com.learnova.repository.UserRepository;
import com.learnova.repository.SubjectRepository;
import com.learnova.model.Subject;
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
    @Mock
    private SubjectRepository subjectRepository;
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
        when(classRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(ClassEntity.builder().id(8L).build()));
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
    void assignedClassesAreDerivedOnlyFromTeacherOwnedSubjects() {
        when(subjectRepository.findByTeacherId(3L)).thenReturn(List.of(
                Subject.builder().classId(1L).teacherId(3L).build(),
                Subject.builder().classId(1L).teacherId(3L).build(),
                Subject.builder().teacherId(3L).build()));
        var owned = ClassEntity.builder().id(1L).name("Owned class").build();
        when(classRepository.findAllById(List.of(1L))).thenReturn(List.of(owned));
        assertEquals(List.of(owned), classService.getAssignedClasses(3L));
        verify(classRepository, never()).findAll();
    }

    @Test
    void rejectsEnrollmentIntoMissingClass() {
        when(classRepository.findByIdForUpdate(8L)).thenReturn(Optional.empty());
        assertThrows(com.learnova.exception.ResourceNotFoundException.class, () -> classService.enrollStudent(3L, 8L));
        verify(enrollmentRepository, never()).save(any());
    }

    @Test
    void rejectsTeacherEnrollmentAsStudent() {
        when(classRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(ClassEntity.builder().id(8L).build()));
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
        when(userRepository.findAllById(List.of(1L, 2L))).thenReturn(List.of(student));

        List<java.util.Map<String, Object>> students = classService.getClassStudents(9L);

        assertEquals(1, students.size());
        assertEquals("Student One", students.get(0).get("fullName"));
        assertEquals("one@example.test", students.get(0).get("email"));
        assertEquals("student", students.get(0).get("role"));
        verify(userRepository).findAllById(List.of(1L, 2L));
        List<java.util.Map<String, Object>> teacherRoster = classService.getClassStudents(9L, false);
        assertEquals("Student One", teacherRoster.get(0).get("fullName"));
        org.junit.jupiter.api.Assertions.assertFalse(teacherRoster.get(0).containsKey("email"));
    }
}
