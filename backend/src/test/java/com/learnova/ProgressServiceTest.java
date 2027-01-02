package com.learnova;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.security.test.context.support.WithMockUser;
import com.learnova.repository.UserRepository;
import com.learnova.repository.TopicRepository;
import com.learnova.repository.TopicCompletionRepository;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
public class ProgressServiceTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;
    @Autowired
    private UserRepository userRepository;
    @Autowired private TopicRepository topicRepository;
    @Autowired private TopicCompletionRepository completionRepository;

    @Test
    @WithMockUser(username = "student@skillnex.com", roles = "STUDENT")
    public void testGetProgressOverview() throws Exception {
        Long studentId = userRepository.findByEmail("student@skillnex.com").orElseThrow().getId();
        perform(get("/api/progress/student/{studentId}/overview", studentId)
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subjectsEnrolled").exists())
                .andExpect(jsonPath("$.overallProgress").exists());
    }

    @Test
    @Transactional
    @WithMockUser(username = "student@skillnex.com", roles = "STUDENT")
    public void testMarkTopicComplete() throws Exception {
        Long studentId = userRepository.findByEmail("student@skillnex.com").orElseThrow().getId();
        var topic = topicRepository.findAll().stream().filter(t -> t.getSubjectId() != null).findFirst().orElseThrow();
        Long topicId = topic.getId();
        Map<String, Object> body = Map.of("subjectId", topic.getSubjectId(), "studentId", studentId);
        perform(post("/api/progress/topic/{topicId}/complete", topicId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.studentId").value(studentId));
        var original = completionRepository.findByStudentIdAndTopicId(studentId, topicId).orElseThrow();
        perform(post("/api/progress/topic/{topicId}/complete", topicId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isOk());
        assertEquals(original.getCompletedAt(), completionRepository.findByStudentIdAndTopicId(studentId, topicId).orElseThrow().getCompletedAt());
        assertEquals(1L, completionRepository.findByStudentId(studentId).stream().filter(c -> c.getTopicId().equals(topicId)).count());

        perform(post("/api/progress/topic/{topicId}/complete", topicId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("subjectId", topic.getSubjectId(), "studentId", studentId + 1000))))
                .andExpect(status().isForbidden());
        perform(post("/api/progress/topic/{topicId}/complete", topicId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("subjectId", topic.getSubjectId() + 1000, "studentId", studentId))))
                .andExpect(status().isBadRequest());
        perform(post("/api/progress/student/{studentId}/complete-topic", studentId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("subjectId", topic.getSubjectId(), "topicId", topicId))))
                .andExpect(status().isOk());
    }

    private final RequestPostProcessor clientAddress = IsolatedMockClient.address();

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mockMvc.perform(request.with(clientAddress));
    }

}
