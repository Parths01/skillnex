package com.learnova.controller;

import com.learnova.config.JwtUtil;
import com.learnova.model.User;
import com.learnova.repository.UserRepository;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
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
     * Body: { email, password, fullName, role }
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> body) {
        String email    = body.get("email");
        String password = body.get("password");
        String fullName = body.get("fullName");
        String role     = body.getOrDefault("role", "student");

        if (!"student".equals(role)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Public registration is limited to student accounts"));
        }

        if (userRepository.existsByEmail(email)) {
            return ResponseEntity.badRequest().body(Map.of("error", "Email already registered"));
        }

        User user = User.builder()
                .email(email)
                .fullName(fullName)
                .role(role)
                .passwordHash(passwordEncoder.encode(password))
                .isActive(true)
                .build();

        User saved = userRepository.save(user);
        String token = jwtUtil.generateToken(saved.getEmail(), "student", saved.getId());

        return ResponseEntity.ok(Map.of(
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
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        String email    = body.get("email");
        String password = body.get("password");

        Optional<User> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid email or password"));
        }

        User user = userOpt.get();
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid email or password"));
        }

        if (!Boolean.TRUE.equals(user.getIsActive())) {
            return ResponseEntity.status(403).body(Map.of("error", "Account is deactivated"));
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
    public ResponseEntity<?> me(jakarta.servlet.http.HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(Map.of("error", "Not authenticated"));
        }
        // Token is already validated by JwtFilter — just return user details from DB
        return ResponseEntity.ok(Map.of("message", "Authenticated"));
    }
}
