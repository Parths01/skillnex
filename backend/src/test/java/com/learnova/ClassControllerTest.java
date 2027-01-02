package com.learnova;

import com.learnova.model.ClassEntity;
import com.learnova.model.Enrollment;
import com.learnova.model.Subject;
import com.learnova.model.User;
import com.learnova.repository.ClassRepository;
import com.learnova.repository.EnrollmentRepository;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ClassControllerTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ClassRepository classes;
    @Autowired SubjectRepository subjects;
    @Autowired EnrollmentRepository enrollments;
    private final RequestPostProcessor clientAddress = IsolatedMockClient.address();

    @Test
    void teacherSeesOnlyAssignedClassesAndMinimumAuthorizedRoster() throws Exception {
        User teacher = makeUser("teacher");
        User otherTeacher = makeUser("teacher");
        User enrolled = makeUser("student");
        User otherEnrolled = makeUser("student");
        ClassEntity own = makeClass("Assigned");
        ClassEntity other = makeClass("Unassigned");
        assign(teacher, own);
        assign(otherTeacher, other);
        enroll(enrolled, own);
        enroll(otherEnrolled, other);
        var actor = as(teacher);
        perform(get("/api/classes").with(actor))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(own.getId()));
        perform(get("/api/classes/{id}", own.getId()).with(actor))
                .andExpect(status().isOk()).andExpect(jsonPath("$.id").value(own.getId()));
        perform(get("/api/classes/{id}", other.getId()).with(actor)).andExpect(status().isForbidden());
        perform(get("/api/classes/{id}/students", other.getId()).with(actor)).andExpect(status().isForbidden());
        perform(get("/api/classes/{id}/students", own.getId()).with(actor))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(enrolled.getId()))
                .andExpect(jsonPath("$[0].fullName").value(enrolled.getFullName()))
                .andExpect(jsonPath("$[0].isActive").value(true))
                .andExpect(jsonPath("$[0].email").doesNotExist())
                .andExpect(jsonPath("$[0].phone").doesNotExist())
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist());

        perform(get("/api/classes").with(as(otherTeacher)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(other.getId()));
        perform(post("/api/classes/enroll").with(actor).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"classId\":" + own.getId() + ",\"studentId\":" + otherEnrolled.getId() + "}"))
                .andExpect(status().isForbidden());
        assertEquals(1, enrollments.findByClassId(own.getId()).size());
    }

    @Test
    void adminCanManageEnrollmentAndStudentSeesOnlyOwnClassesWithoutRoster() throws Exception {
        User admin = makeUser("admin");
        User student = makeUser("student");
        User teacher = makeUser("teacher");
        ClassEntity own = makeClass("Enrollment class");
        ClassEntity other = makeClass("Other class");
        var actor = as(admin);
        for (int i = 0; i < 2; i++) {
            perform(post("/api/classes/enroll").with(actor).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"classId\":" + own.getId() + ",\"studentId\":" + student.getId() + "}"))
                    .andExpect(status().isCreated()).andExpect(jsonPath("$.studentId").value(student.getId()));
        }
        assertEquals(1, enrollments.findByClassId(own.getId()).size());
        perform(post("/api/classes/enroll").with(actor).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"classId\":" + own.getId() + ",\"studentId\":" + teacher.getId() + "}"))
                .andExpect(status().isBadRequest());
        perform(get("/api/classes").with(actor)).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(own.getId().intValue())))
                .andExpect(jsonPath("$[*].id", hasItem(other.getId().intValue())));
        perform(get("/api/classes/{id}/students", own.getId()).with(actor))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].email").value(student.getEmail()));
        perform(get("/api/classes").with(as(student))).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(own.getId()));
        perform(get("/api/classes/{id}", own.getId()).with(as(student))).andExpect(status().isOk());
        perform(get("/api/classes/{id}", other.getId()).with(as(student))).andExpect(status().isForbidden());
        perform(get("/api/classes/{id}/students", own.getId()).with(as(student))).andExpect(status().isForbidden());
    }

    @Test
    void unassignedTeacherSeesAnEmptyListAndNoRosterAccess() throws Exception {
        User teacher = makeUser("teacher");
        ClassEntity cls = makeClass("Unassigned class");
        perform(get("/api/classes").with(as(teacher))).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        perform(get("/api/classes/{id}/students", cls.getId()).with(as(teacher))).andExpect(status().isForbidden());
        perform(get("/api/classes")).andExpect(status().isUnauthorized());
    }

    private ClassEntity makeClass(String name) {
        return classes.saveAndFlush(ClassEntity.builder().name(name).build());
    }
    private void assign(User teacher, ClassEntity cls) {
        subjects.saveAndFlush(Subject.builder().name("Course").teacherId(teacher.getId()).classId(cls.getId()).build());
    }
    private void enroll(User student, ClassEntity cls) {
        enrollments.saveAndFlush(Enrollment.builder().studentId(student.getId()).classId(cls.getId()).build());
    }
    private User makeUser(String role) {
        return users.saveAndFlush(User.builder().email("class-test-" + UUID.randomUUID() + "@example.test")
                .fullName("Class " + role).role(role).isActive(true).build());
    }
    private RequestPostProcessor as(User actor) {
        return user(actor.getEmail()).roles(actor.getRole().toUpperCase(java.util.Locale.ROOT));
    }
    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(clientAddress));
    }
}
