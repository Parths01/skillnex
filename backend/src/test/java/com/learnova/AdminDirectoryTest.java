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
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdminDirectoryTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ClassRepository classes;
    @Autowired SubjectRepository subjects;
    @Autowired EnrollmentRepository enrollments;

    @Test @WithMockUser(roles = "ADMIN")
    void directoryPaginatesAndFiltersAllMatchingAccountsWithoutProfileData() throws Exception {
        User older = user("scope-paging-one@example.test", "Directory match % literal", "student", true);
        User newer = user("scope-paging-two@example.test", "Directory match two", "student_self", false);
        user("scope-paging-three@example.test", "Directory match three", "teacher", true);

        perform(get("/api/users").param("query", "DIRECTORY MATCH").param("role","student").param("size","1").param("page","0"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2)).andExpect(jsonPath("$.content[0].id").value(newer.getId()))
                .andExpect(jsonPath("$.content[0].role").value("student"))
                .andExpect(jsonPath("$.content[0].phone").doesNotExist()).andExpect(jsonPath("$.content[0].avatarUrl").doesNotExist())
                .andExpect(jsonPath("$.content[0].passwordHash").doesNotExist());
        perform(get("/api/users").param("query","DIRECTORY MATCH").param("role","student").param("size","1").param("page","1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(older.getId()));
        perform(get("/api/users").param("query","% literal").param("status","active"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(older.getId()));
        perform(get("/api/users").param("query","DIRECTORY MATCH").param("status","inactive"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(newer.getId()));
        perform(get("/api/users/summary")).andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(users.count()))
                .andExpect(jsonPath("$.active").value(users.countByIsActiveTrue()))
                .andExpect(jsonPath("$.students", greaterThanOrEqualTo(2)));
        perform(get("/api/users").param("sort","passwordHash,asc")).andExpect(status().isBadRequest());
        perform(get("/api/users").param("status","unknown")).andExpect(status().isBadRequest());
    }

    @Test @WithMockUser(roles = "ADMIN")
    void invalidFieldUpdatesRejectWholeRequestAndCannotChangeRoles() throws Exception {
        User learner = user("immutable-learner@example.test", "Unchanged", "student", true);
        for (String update : new String[]{
                "{\"role\":\"admin\",\"isActive\":false}",
                "{\"fullName\":42,\"isActive\":false}",
                "{\"fullName\":\"   \"}",
                "{\"phone\":{} }",
                "{}"}) {
            perform(put("/api/users/{id}",learner.getId()).contentType(MediaType.APPLICATION_JSON).content(update))
                    .andExpect(status().isBadRequest());
            User saved = users.findById(learner.getId()).orElseThrow();
            assertEquals("student", saved.getRole());
            assertEquals("Unchanged", saved.getFullName());
            assertTrue(saved.getIsActive());
        }
        perform(put("/api/users/{id}",learner.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"fullName\":\"Updated learner\",\"isActive\":false}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.fullName").value("Updated learner"))
                .andExpect(jsonPath("$.isActive").value(false)).andExpect(jsonPath("$.phone").doesNotExist());
    }

    @Test @WithMockUser(roles = "TEACHER")
    void teacherCannotReadAdminDirectoryOrClassRoster() throws Exception {
        perform(get("/api/users")).andExpect(status().isForbidden());
        perform(get("/api/users/summary")).andExpect(status().isForbidden());
        perform(get("/api/admin/classes")).andExpect(status().isForbidden());
        perform(get("/api/admin/classes/1/roster")).andExpect(status().isForbidden());
        perform(get("/api/admin/classes/1/subjects")).andExpect(status().isForbidden());
    }

    @Test @WithMockUser(roles = "ADMIN")
    void classDirectoryShowsRealRosterAndSubjectTeacherAssignmentsOnlyWithinClass() throws Exception {
        User t = user("class-directory-t@example.test","Assigned staff","teacher",true);
        User s1 = user("class-directory-s1@example.test","Enrolled only here","student",true);
        User s2 = user("class-directory-s2@example.test","Other class learner","student",true);
        ClassEntity one = classes.saveAndFlush(ClassEntity.builder().name("Directory class ! 1").gradeLevel("MCA").build());
        ClassEntity two = classes.saveAndFlush(ClassEntity.builder().name("Other class 2").build());
        enrollments.saveAndFlush(Enrollment.builder().classId(one.getId()).studentId(s1.getId()).build());
        enrollments.saveAndFlush(Enrollment.builder().classId(two.getId()).studentId(s2.getId()).build());
        subjects.saveAndFlush(Subject.builder().classId(one.getId()).teacherId(t.getId()).name("Class 1 subject").build());
        subjects.saveAndFlush(Subject.builder().classId(one.getId()).name("Class 1 unassigned").build());
        subjects.saveAndFlush(Subject.builder().classId(two.getId()).name("Other subject").build());

        perform(get("/api/admin/classes").param("query","Directory class !").param("size","1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(one.getId()))
                .andExpect(jsonPath("$.content[0].enrolledStudents").value(1))
                .andExpect(jsonPath("$.content[0].subjects").value(2))
                .andExpect(jsonPath("$.content[0].activeTeachers").value(1));
        perform(get("/api/admin/classes/{id}/roster",one.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(s1.getId()))
                .andExpect(jsonPath("$.content[0].fullName").value("Enrolled only here"))
                .andExpect(jsonPath("$.content[0].email").doesNotExist())
                .andExpect(jsonPath("$.content[0].phone").doesNotExist());
        perform(get("/api/admin/classes/{id}/subjects",one.getId()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].teacherName").value("Assigned staff"))
                .andExpect(jsonPath("$.content[0].teacherActive").value(true))
                .andExpect(jsonPath("$.content[0].teacherEmail").doesNotExist());
        perform(get("/api/admin/classes/{id}/roster",Long.MAX_VALUE))
                .andExpect(status().isNotFound());
        perform(get("/api/admin/classes").param("size","101")).andExpect(status().isBadRequest());
    }

    private User user(String email, String name, String role, boolean active) {
        return users.saveAndFlush(User.builder().email(email).fullName(name).role(role)
                .phone("private fixture phone").avatarUrl("private fixture avatar").isActive(active).build());
    }

    private final RequestPostProcessor clientAddress = IsolatedMockClient.address();

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(clientAddress));
    }

}
