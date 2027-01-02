package com.learnova;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class CurriculumControllerTest {
    @Autowired MockMvc mvc;

    @Test void catalogRequiresAuthentication() throws Exception {
        perform(get("/api/curriculum")).andExpect(status().isUnauthorized());
        perform(get("/api/curriculum/filters")).andExpect(status().isUnauthorized());
    }

    @Test @WithMockUser(roles = "STUDENT")
    void bundledCatalogCoversAllGradesAndMinimumVerifiedChapterCount() throws Exception {
        perform(get("/api/curriculum").param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(org.hamcrest.Matchers.greaterThanOrEqualTo(611)))
                .andExpect(jsonPath("$.content[0].sourceRefs").doesNotExist());
        perform(get("/api/curriculum/filters"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.grades.length()").value(12));
    }

    @Test @WithMockUser(roles = "STUDENT")
    void studentCanBrowseCatalogWithSafePaginationAndMissingResourceErrors() throws Exception {
        perform(get("/api/curriculum").param("grade", "6").param("size", "2"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.size").value(2)).andExpect(jsonPath("$.totalElements").isNumber());
        perform(get("/api/curriculum/filters"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.grades").isArray()).andExpect(jsonPath("$.subjects").isArray());
        perform(get("/api/curriculum").param("grade", "13")).andExpect(status().isBadRequest());
        perform(get("/api/curriculum/definitely-not-a-chapter")).andExpect(status().isNotFound());
    }

    private final RequestPostProcessor clientAddress = IsolatedMockClient.address();

    private ResultActions perform(MockHttpServletRequestBuilder request) throws Exception {
        return mvc.perform(request.with(clientAddress));
    }

}
