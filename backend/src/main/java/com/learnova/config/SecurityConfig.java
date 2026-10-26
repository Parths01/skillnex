package com.learnova.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.web.cors.CorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final CorsConfigurationSource corsConfigurationSource;
    private final JwtFilter jwtFilter;

    public SecurityConfig(CorsConfigurationSource corsConfigurationSource, JwtFilter jwtFilter) {
        this.corsConfigurationSource = corsConfigurationSource;
        this.jwtFilter = jwtFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource))
            .csrf(csrf -> csrf.disable())
            .headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::disable))
            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/api/auth/register", "/api/auth/login", "/actuator/health", "/h2-console/**", "/error").permitAll()
                .requestMatchers("/api/auth/**").authenticated()
                .requestMatchers("/api/users/**").hasRole("ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/classes/**")
                    .hasRole("ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/classes/**")
                    .authenticated()
                .requestMatchers(HttpMethod.POST, "/api/subjects/*/materials")
                    .hasRole("TEACHER")
                .requestMatchers(HttpMethod.GET, "/api/subjects/*/materials/*/content")
                    .hasAnyRole("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.POST, "/api/subjects/**", "/api/topics/**")
                    .hasAnyRole("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.GET, "/api/subjects/**", "/api/topics/**")
                    .authenticated()
                .requestMatchers("/api/questions/**")
                    .hasAnyRole("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.POST, "/api/quizzes")
                    .hasRole("TEACHER")
                .requestMatchers(HttpMethod.POST, "/api/quizzes/*/submit")
                    .hasRole("STUDENT")
                .requestMatchers("/api/quizzes/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/exams")
                    .hasRole("TEACHER")
                .requestMatchers(HttpMethod.POST, "/api/exams/*/start", "/api/exams/attempts/*/submit")
                    .hasRole("STUDENT")
                .requestMatchers("/api/exams/**").authenticated()
                .requestMatchers(HttpMethod.PUT, "/api/doubts/*/answer")
                    .hasAnyRole("ADMIN", "TEACHER")
                .requestMatchers(HttpMethod.PUT, "/api/doubts/*/ai-solve")
                    .hasAnyRole("ADMIN", "TEACHER")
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

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
