package com.learnova.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.learnova.dto.ApiErrorResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfigurationSource;
import java.time.Instant;
import java.util.Map;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final CorsConfigurationSource corsConfigurationSource;
    private final JwtFilter jwtFilter;
    private final ObjectMapper objectMapper;

    public SecurityConfig(CorsConfigurationSource corsConfigurationSource, JwtFilter jwtFilter, ObjectMapper objectMapper) {
        this.corsConfigurationSource = corsConfigurationSource;
        this.jwtFilter = jwtFilter;
        this.objectMapper = objectMapper;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource))
            .csrf(csrf -> csrf.disable())
            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((request, response, exception) ->
                    writeSecurityError(request.getRequestURI(), response, HttpStatus.UNAUTHORIZED, "Authentication required"))
                .accessDeniedHandler((request, response, exception) ->
                    writeSecurityError(request.getRequestURI(), response, HttpStatus.FORBIDDEN, "Access denied")))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/").permitAll()
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers("/api/auth/register", "/api/auth/login", "/actuator/health", "/h2-console/**", "/error").permitAll()
                .requestMatchers("/api/auth/**").authenticated()
                .requestMatchers("/api/users/**", "/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/teacher/**").hasRole("TEACHER")
                // Role gates complement the services' class and resource-level checks.
                .requestMatchers("/api/material-publications/teacher", "/api/material-publications/teacher/**").hasRole("TEACHER")
                .requestMatchers("/api/material-publications/student", "/api/material-publications/student/**").hasRole("STUDENT")
                .requestMatchers(HttpMethod.GET, "/api/assignments/*/submissions").hasRole("TEACHER")
                .requestMatchers(HttpMethod.GET, "/api/assignments", "/api/assignments/*").hasAnyRole("TEACHER", "STUDENT")
                .requestMatchers(HttpMethod.POST, "/api/assignments/*/submit").hasRole("STUDENT")
                .requestMatchers(HttpMethod.POST, "/api/assignments", "/api/assignments/*/publish").hasRole("TEACHER")
                .requestMatchers(HttpMethod.PUT, "/api/assignments/*", "/api/assignments/*/submissions/*/grade").hasRole("TEACHER")
                .requestMatchers("/api/assignments/**", "/api/assignments").denyAll()
                .requestMatchers(HttpMethod.GET, "/api/class-announcements", "/api/class-announcements/classes").hasAnyRole("TEACHER", "STUDENT")
                .requestMatchers(HttpMethod.POST, "/api/class-announcements").hasRole("TEACHER")
                .requestMatchers(HttpMethod.PUT, "/api/class-announcements/*/withdraw").hasRole("TEACHER")
                .requestMatchers("/api/class-announcements/**", "/api/class-announcements").denyAll()
                .requestMatchers(HttpMethod.POST, "/api/classes/**")
                    .hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/classes/*/students")
                    .hasAnyRole("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.GET, "/api/classes/**")
                    .authenticated()
                .requestMatchers(HttpMethod.POST, "/api/subjects/*/materials", "/api/subjects/*/materials/notes")
                    .hasRole("TEACHER")
                .requestMatchers(HttpMethod.GET, "/api/subjects/*/materials", "/api/subjects/*/materials/*/content")
                    .hasAnyRole("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.PUT, "/api/subjects/**", "/api/topics/**")
                    .hasAnyRole("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.DELETE, "/api/subjects/**", "/api/topics/**")
                    .hasAnyRole("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.POST, "/api/subjects/**", "/api/topics/**")
                    .hasAnyRole("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.GET, "/api/subjects/**", "/api/topics/**")
                    .authenticated()
                .requestMatchers(HttpMethod.GET, "/api/questions/subject/*/practice").authenticated()
                .requestMatchers("/api/questions/**")
                    .hasAnyRole("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.POST, "/api/quizzes")
                    .hasRole("TEACHER")
                .requestMatchers(HttpMethod.POST, "/api/quizzes/*/publish")
                    .hasAnyRole("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.PUT, "/api/quizzes/*")
                    .hasAnyRole("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.POST, "/api/quizzes/*/submit")
                    .hasRole("STUDENT")
                .requestMatchers("/api/quizzes/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/exams")
                    .hasRole("TEACHER")
                .requestMatchers(HttpMethod.POST, "/api/exams/*/publish", "/api/exams/*/close")
                    .hasAnyRole("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.PUT, "/api/exams/*")
                    .hasAnyRole("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.POST, "/api/exams/*/start", "/api/exams/attempts/*/submit")
                    .hasRole("STUDENT")
                .requestMatchers("/api/exams/**").authenticated()
                .requestMatchers(HttpMethod.PUT, "/api/doubts/*/answer")
                    .hasAnyRole("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.PUT, "/api/doubts/*/ai-solve")
                    .hasAnyRole("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.POST, "/api/doubts")
                    .hasRole("STUDENT")
                .requestMatchers(HttpMethod.GET, "/api/doubts", "/api/doubts/")
                    .hasAnyRole("ADMIN", "TEACHER")
                .requestMatchers("/api/doubts/**").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/notifications/recipients")
                    .hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/notifications")
                    .hasRole("ADMIN")
                .requestMatchers("/api/ai/**", "/api/progress/**", "/api/notifications/**")
                    .authenticated()
                .requestMatchers(HttpMethod.POST, "/api/proctor/**")
                    .hasRole("STUDENT")
                .requestMatchers(HttpMethod.GET, "/api/proctor/**")
                    .hasAnyRole("ADMIN", "TEACHER")
                .requestMatchers("/actuator/**").hasRole("ADMIN")
                .anyRequest().authenticated()
            )
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    private void writeSecurityError(
            String path, HttpServletResponse response, HttpStatus status, String message) throws java.io.IOException {
        response.setStatus(status.value());
        response.setContentType("application/json");
        objectMapper.writeValue(response.getOutputStream(), new ApiErrorResponse(
                Instant.now(), status.value(), status.getReasonPhrase(), message, path, Map.of()));
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
