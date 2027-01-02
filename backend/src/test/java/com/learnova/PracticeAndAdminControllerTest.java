package com.learnova;

import com.learnova.model.Question;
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
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
    @WithMockUser(roles = "STUDENT")
    void studentCanBrowseStandalonePracticeButNotQuizAnswerKeysOrQuestionBank() throws Exception {
        Long subjectId = subjects.findAll().getFirst().getId();
        var practice = question(subjectId, null, "Standalone practice regression");
        var quizQuestion = question(subjectId, quizzes.findAll().getFirst().getId(), "Quiz answer key regression");
        questions.saveAndFlush(practice);
        questions.saveAndFlush(quizQuestion);
        mvc.perform(get("/api/questions/subject/{subject}/practice", subjectId).param("size", "100"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].questionText", hasItem(practice.getQuestionText())))
                .andExpect(jsonPath("$.content[*].questionText", not(hasItem(quizQuestion.getQuestionText()))));
        mvc.perform(get("/api/questions")).andExpect(status().isForbidden());
        mvc.perform(get("/api/questions/{id}", quizQuestion.getId())).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminCanCreateTeacherWithHashedPassword() throws Exception {
        var email = "teacher-regression@example.test";
        mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"fullName\":\"Test Teacher\",\"password\":\"StrongPassword123!\",\"role\":\"teacher\",\"ageConfirmed\":true}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.role").value("teacher"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
        assertTrue(encoder.matches("StrongPassword123!", users.findByEmail(email).orElseThrow().getPasswordHash()));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void administratorCannotProvisionUserWithoutAdultConfirmation() throws Exception {
        var email = "age-blocked@example.test";
        mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"fullName\":\"Blocked\",\"password\":\"StrongPassword123!\",\"role\":\"teacher\",\"ageConfirmed\":false}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.ageConfirmed").exists());
        assertTrue(users.findByEmail(email).isEmpty());
    }

    @Test
    @WithMockUser(roles = "STUDENT")
    void publicUserCannotProvisionPrivilegedAccount() throws Exception {
        mvc.perform(post("/api/users").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"blocked@example.test\",\"fullName\":\"Blocked\",\"password\":\"StrongPassword123!\",\"role\":\"admin\",\"ageConfirmed\":true}"))
                .andExpect(status().isForbidden());
    }

    private Question question(Long subject, Long quiz, String name) {
        Question q = new Question();
        q.setSubjectId(subject); q.setQuizId(quiz); q.setQuestionText(name);
        q.setOptionA("A"); q.setOptionB("B"); q.setCorrectOption("A"); q.setMarks(1);
        return q;
    }
}
