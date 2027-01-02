package com.learnova.controller;

import com.learnova.config.JwtUtil;
import com.learnova.dto.AuthLoginRequest;
import com.learnova.dto.AuthRegisterRequest;
import com.learnova.model.User;
import com.learnova.repository.UserRepository;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.validation.annotation.Validated;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@Validated
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthController(UserRepository userRepository,
                          PasswordEncoder passwordEncoder,
                          JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    /**
     * POST /api/auth/register
     * Body: { email, password, fullName, role, ageConfirmed }
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@Valid @RequestBody AuthRegisterRequest request) {
        String role = request.role() == null || request.role().isBlank() ? "student" : request.role();

        if (!"student".equals(role)) {
            throw new AccessDeniedException("Public registration is limited to student accounts");
        }

        if (request.password().getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at most 72 UTF-8 bytes");
        }

        if (userRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }

        User user = User.builder()
                .email(request.email())
                .fullName(request.fullName())
                .role(role)
                .passwordHash(passwordEncoder.encode(request.password()))
                .isActive(true)
                .build();

        User saved = userRepository.save(user);
        String token = jwtUtil.generateToken(saved.getEmail(), "student", saved.getId());

        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of(
            "token", token,
            "id", saved.getId(),
            "userId", saved.getId(),
            "email", saved.getEmail(),
            "fullName", saved.getFullName(),
            "role", "student"
        ));
    }

    /**
     * POST /api/auth/login
     * Body: { email, password }
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody AuthLoginRequest request) {

        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            throw new AccessDeniedException("Account is deactivated");
        }

        String role = normalizeRole(user.getRole());
        String token = jwtUtil.generateToken(user.getEmail(), role, user.getId());

        return ResponseEntity.ok(Map.of(
            "token", token,
            "id", user.getId(),
            "userId", user.getId(),
            "email", user.getEmail(),
            "fullName", user.getFullName() != null ? user.getFullName() : "",
            "role", role
        ));
    }

    private String normalizeRole(String role) {
        if ("platform_admin".equals(role) || "school_admin".equals(role) || "admin".equals(role)) return "admin";
        if ("student_self".equals(role) || "student_school".equals(role) || "student".equals(role)) return "student";
        return role;
    }

    /**
     * GET /api/auth/me  — get current user from token
     */
    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<?> me(jakarta.servlet.http.HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw new AuthenticationCredentialsNotFoundException("Authentication required");
        }
        // Token is already validated by JwtFilter — just return user details from DB
        return ResponseEntity.ok(Map.of("message", "Authenticated"));
    }
}
