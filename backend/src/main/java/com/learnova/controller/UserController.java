package com.learnova.controller;

import com.learnova.dto.UserResponse;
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

    public UserController(UserRepository userRepository) {
        this.userRepository = userRepository;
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
    public ResponseEntity<?> updateUser(@PathVariable Long id, @RequestBody Map<String, Object> updates) {
        Optional<User> opt = userRepository.findById(id);
        if (opt.isEmpty()) {
            throw new com.learnova.exception.ResourceNotFoundException();
        }
        User user = opt.get();
        if (updates.containsKey("fullName")) {
            user.setFullName((String) updates.get("fullName"));
        }
        if (updates.containsKey("phone")) {
            user.setPhone((String) updates.get("phone"));
        }
        if (updates.containsKey("isActive")) {
            user.setIsActive(Boolean.valueOf(updates.get("isActive").toString()));
        }
        User saved = userRepository.save(user);
        return ResponseEntity.ok(UserResponse.from(saved));
    }
}
