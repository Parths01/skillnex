package com.learnova.config;

import com.learnova.model.User;
import com.learnova.repository.UserRepository;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class JwtFilterTest {

    private final JwtUtil jwtUtil = mock(JwtUtil.class);
    private final UserRepository userRepository = mock(UserRepository.class);
    private final JwtFilter filter = new JwtFilter(jwtUtil, userRepository);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void derivesAuthorityFromCurrentActiveUserInsteadOfTokenRole() throws Exception {
        when(jwtUtil.validateToken("token")).thenReturn(true);
        when(jwtUtil.getEmailFromToken("token")).thenReturn("teacher@example.test");
        when(userRepository.findByEmail("teacher@example.test")).thenReturn(Optional.of(
                User.builder()
                        .email("teacher@example.test")
                        .role("teacher")
                        .isActive(true)
                        .build()));

        filter.doFilter(requestWithToken(), new MockHttpServletResponse(), emptyChain());

        var authentication = SecurityContextHolder.getContext().getAuthentication();
        assertEquals("ROLE_TEACHER", authentication.getAuthorities().iterator().next().getAuthority());
        verify(jwtUtil, never()).getRoleFromToken("token");
    }

    @Test
    void doesNotAuthenticateInactiveUsers() throws Exception {
        when(jwtUtil.validateToken("token")).thenReturn(true);
        when(jwtUtil.getEmailFromToken("token")).thenReturn("inactive@example.test");
        when(userRepository.findByEmail("inactive@example.test")).thenReturn(Optional.of(
                User.builder()
                        .email("inactive@example.test")
                        .role("admin")
                        .isActive(false)
                        .build()));

        filter.doFilter(requestWithToken(), new MockHttpServletResponse(), emptyChain());

        assertNull(SecurityContextHolder.getContext().getAuthentication());
    }

    private MockHttpServletRequest requestWithToken() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer token");
        return request;
    }

    private FilterChain emptyChain() {
        return (request, response) -> { };
    }
}
