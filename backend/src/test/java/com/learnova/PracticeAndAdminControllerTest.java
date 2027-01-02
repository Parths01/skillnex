package com.learnova;

import com.learnova.model.Question;
import com.learnova.model.User;
import com.learnova.repository.QuestionRepository;
import com.learnova.repository.SubjectRepository;
import com.learnova.repository.QuizRepository;
import com.learnova.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PracticeAndAdminControllerTest {
    @Autowired MockMvc mvc;
    @Autowired QuestionRepository questions;
    @Autowired SubjectRepository subjects;
    @Autowired QuizRepository quizzes;
    @Autowired UserRepository users;
    @Autowired PasswordEncoder encoder;

    @Test
    @WithMockUser(username = "student1@gmail.com", roles = "STUDENT")
    void studentCanBrowseStandalonePracticeButNotQuizAnswerKeysOrQuestionBank() throws Exception {
        Long subjectId = subjects.saveAndFlush(com.learnova.model.Subject.builder().name("Standalone practice fixture").build()).getId();
        var practice = question(subjectId, null, "Standalone practice regression");
        var quizQuestion = question(subjectId, quizzes.findAll().getFirst().getId(), "Quiz answer key regression");
        questions.saveAndFlush(practice);
        questions.saveAndFlush(quizQuestion);
        perform(get("/api/questions/subject/{subject}/practice", subjectId).param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].questionText", hasItem(practice.getQuestionText())))
                .andExpect(jsonPath("$.content[*].questionText", not(hasItem(quizQuestion.getQuestionText()))));
        perform(get("/api/questions")).andExpect(status().isForbidden());
        perform(get("/api/questions/{id}", quizQuestion.getId())).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanCreateTeacherWithHashedPassword() throws Exception {
        var email = "teacher-regression@example.test";
        perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"fullName\":\"Test Teacher\",\"password\":\"StrongPassword123!\",\"role\":\"teacher\",\"ageConfirmed\":true}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("teacher"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        assertTrue(encoder.matches("StrongPassword123!", users.findByEmail(email).orElseThrow().getPasswordHash()));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCannotProvisionUserWithoutAdultConfirmation() throws Exception {
        var email = "age-blocked@example.test";
        perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"fullName\":\"Blocked\",\"password\":\"StrongPassword123!\",\"role\":\"teacher\",\"ageConfirmed\":false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.ageConfirmed").exists());
        assertTrue(users.findByEmail(email).isEmpty());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void publicUserCannotProvisionPrivilegedAccount() throws Exception {
        perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"blocked@example.test\",\"fullName\":\"Blocked\",\"password\":\"StrongPassword123!\",\"role\":\"admin\",\"ageConfirmed\":true}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "self-status@example.test", roles = "ADMIN")
    void administratorCannotChangeOwnOrOtherAdministratorStatus() throws Exception {
        User self = makeUser("self-status@example.test", "admin");
        User other = makeUser("other-status@example.test", "platform_admin");
        for (User target : java.util.List.of(self, other)) {
            perform(put("/api/users/{id}", target.getId()).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"isActive\":false}"))
                    .andExpect(status().isForbidden());
            assertTrue(users.findById(target.getId()).orElseThrow().getIsActive());
        }
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCanUpdateTeacherStudentStatusOnlyWithBooleanValue() throws Exception {
        User teacher = makeUser("teacher-status@example.test", "teacher");
        User student = makeUser("student-status@example.test", "student");
        for (String invalid : java.util.List.of("{\"isActive\":\"false\"}", "{\"isActive\":null}", "{\"isActive\":0}")) {
            perform(put("/api/users/{id}", teacher.getId()).contentType(MediaType.APPLICATION_JSON).content(invalid))
                    .andExpect(status().isBadRequest());
            assertTrue(users.findById(teacher.getId()).orElseThrow().getIsActive());
        }
        for (User target : java.util.List.of(teacher, student)) {
            perform(put("/api/users/{id}", target.getId()).contentType(MediaType.APPLICATION_JSON)
                            .content("{\"isActive\":false}"))
                    .andExpect(status().isOk()).andExpect(jsonPath("$.isActive").value(false));
            assertFalse(users.findById(target.getId()).orElseThrow().getIsActive());
        }
    }

    private User makeUser(String email, String role) {
        return users.saveAndFlush(User.builder().email(email).role(role).fullName("Status Test").isActive(true).build());
    }

    private Question question(Long subject, Long quiz, String name) {
        Question q = new Question();
        q.setSubjectId(subject); q.setQuizId(quiz); q.setQuestionText(name);
        q.setOptionA("A"); q.setOptionB("B"); q.setCorrectOption("A"); q.setMarks(1);
        return q;
    }

    private final RequestPostProcessor clientAddress = IsolatedMockClient.address();

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(clientAddress));
    }

}
