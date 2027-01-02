package com.learnova.controller;

import com.learnova.dto.UserResponse;
import com.learnova.dto.AuthRegisterRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;
import java.nio.charset.StandardCharsets;
import com.learnova.model.User;
import com.learnova.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.util.Map;
import java.util.Optional;
import java.util.List;
import java.util.Locale;

@RestController
@RequestMapping("/api/users")
@SecurityRequirement(name = "bearerAuth")
public class UserController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping
    public ResponseEntity<UserResponse> createUser(@Valid @RequestBody AuthRegisterRequest request) {
        String role = request.role() == null ? "student" : request.role().toLowerCase(Locale.ROOT);
        if (!List.of("student", "teacher", "admin").contains(role)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid role");
        }
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must be at most 72 UTF-8 bytes");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        User saved = userRepository.save(User.builder().email(request.email()).fullName(request.fullName())
                .role(role).passwordHash(passwordEncoder.encode(request.password())).isActive(true).build());
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResponse.from(saved));
    }

    @GetMapping
    public ResponseEntity<Page<UserResponse>> getAllUsers(
            @RequestParam(required = false) String role, Pageable pageable) {
        Page<User> users = role != null && !role.isBlank() && !"all".equalsIgnoreCase(role)
                ? userRepository.findByRoleIn(rolesForFilter(role), pageable)
                : userRepository.findAll(pageable);
        return ResponseEntity.ok(users.map(UserResponse::from));
    }

    private List<String> rolesForFilter(String role) {
        return switch (role.toLowerCase(Locale.ROOT)) {
            case "admin" -> List.of("admin", "platform_admin", "school_admin");
            case "student" -> List.of("student", "student_self", "student_school");
            default -> List.of(role.toLowerCase(Locale.ROOT));
        };
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable Long id) {
        return userRepository.findById(id)
                .map(UserResponse::from)
                .map(ResponseEntity::ok)
                .orElseThrow(com.learnova.exception.ResourceNotFoundException::new);
    }

    @PutMapping("/{id}")
    public ResponseEntity<?> updateUser(@PathVariable Long id, @RequestBody Map<String, Object> updates, Authentication authentication) {
        Optional<User> opt = userRepository.findById(id);
        if (opt.isEmpty()) {
            throw new com.learnova.exception.ResourceNotFoundException();
        }
        User user = opt.get();
        // Validate status requests before making any mutations; prevent administrator account lockout.
        if (updates.containsKey("isActive")) {
            if (!(updates.get("isActive") instanceof Boolean)) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "isActive must be a JSON boolean");
            }
            String role = user.getRole() == null ? "" : user.getRole().toLowerCase(Locale.ROOT);
            if (List.of("admin", "platform_admin", "school_admin").contains(role)
                    || (authentication != null && user.getEmail().equalsIgnoreCase(authentication.getName()))) {
                throw new AccessDeniedException("Administrator account statuses cannot be changed");
            }
        }
        if (updates.containsKey("fullName")) {
            user.setFullName((String) updates.get("fullName"));
        }
        if (updates.containsKey("phone")) {
            user.setPhone((String) updates.get("phone"));
        }
        if (updates.containsKey("isActive")) {
            user.setIsActive((Boolean) updates.get("isActive"));
        }
        User saved = userRepository.save(user);
        return ResponseEntity.ok(UserResponse.from(saved));
    }
}
