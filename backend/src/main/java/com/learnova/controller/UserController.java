package com.learnova.controller;

import com.learnova.dto.AdminUserSummary;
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
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

import java.util.Map;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@RestController
@RequestMapping("/api/users")
@SecurityRequirement(name = "bearerAuth")
public class UserController {
    private static final Set<String> ROLES = Set.of("student", "teacher", "admin");
    private static final Set<String> DIRECTORY_SORTS = Set.of("id", "fullName", "email", "role", "isActive");
    private static final Set<String> UPDATE_FIELDS = Set.of("isActive", "fullName", "phone");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @PostMapping
    public ResponseEntity<AdminUserSummary> createUser(@Valid @RequestBody AuthRegisterRequest request) {
        String role = request.role() == null ? "student" : request.role().trim().toLowerCase(Locale.ROOT);
        if (!ROLES.contains(role)) throw badRequest("Invalid role");
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw badRequest("Password must be at most 72 UTF-8 bytes");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }
        User saved = userRepository.save(User.builder().email(request.email()).fullName(request.fullName().trim())
                .role(role).passwordHash(passwordEncoder.encode(request.password())).isActive(true).build());
        return ResponseEntity.status(HttpStatus.CREATED).body(AdminUserSummary.from(saved));
    }

    @GetMapping
    public ResponseEntity<Page<AdminUserSummary>> getAllUsers(
            @RequestParam(defaultValue = "all") String role,
            @RequestParam(defaultValue = "all") String status,
            @RequestParam(defaultValue = "") String query,
            @PageableDefault(size = 25, sort = "id", direction = Sort.Direction.DESC) Pageable pageable) {
        String roleFilter = role.trim().toLowerCase(Locale.ROOT);
        String statusFilter = status.trim().toLowerCase(Locale.ROOT);
        if (!"all".equals(roleFilter) && !ROLES.contains(roleFilter)) throw badRequest("Invalid role filter");
        if (!Set.of("all", "active", "inactive").contains(statusFilter)) throw badRequest("Invalid status filter");
        if (query.length() > 254) throw badRequest("Search must be at most 254 characters");
        if (pageable.getSort().stream().anyMatch(order -> !DIRECTORY_SORTS.contains(order.getProperty()))) {
            throw badRequest("Unsupported directory sort");
        }
        // Stable pagination even for callers choosing a non-unique public sort.
        Sort sort = pageable.getSort();
        if (sort.getOrderFor("id") == null) sort = sort.and(Sort.by("id"));
        Pageable bounded = PageRequest.of(pageable.getPageNumber(), Math.min(pageable.getPageSize(), 100), sort);
        Page<User> users = userRepository.findAdminDirectory(
                "all".equals(roleFilter), rolesForFilter(roleFilter), "all".equals(statusFilter),
                !"inactive".equals(statusFilter), query.trim().toLowerCase(Locale.ROOT), bounded);
        return ResponseEntity.ok(users.map(AdminUserSummary::from));
    }

    @GetMapping("/summary")
    public Map<String, Long> directorySummary() {
        long total = userRepository.count();
        long active = userRepository.countByIsActiveTrue();
        return Map.of("total", total, "active", active, "inactive", total - active,
                "students", userRepository.countAdminDirectoryRoles(rolesForFilter("student")),
                "teachers", userRepository.countAdminDirectoryRoles(rolesForFilter("teacher")),
                "admins", userRepository.countAdminDirectoryRoles(rolesForFilter("admin")));
    }

    private List<String> rolesForFilter(String role) {
        return switch (role) {
            case "admin" -> List.of("admin", "platform_admin", "school_admin");
            case "student" -> List.of("student", "student_self", "student_school");
            default -> List.of(role);
        };
    }

    @GetMapping("/{id}")
    public ResponseEntity<AdminUserSummary> getUserById(@PathVariable Long id) {
        return userRepository.findById(id)
                .map(AdminUserSummary::from).map(ResponseEntity::ok)
                .orElseThrow(com.learnova.exception.ResourceNotFoundException::new);
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<AdminUserSummary> updateUser(@PathVariable Long id,
            @RequestBody Map<String, Object> updates, Authentication authentication) {
        User user = userRepository.findAdminUpdateTarget(id).orElseThrow(com.learnova.exception.ResourceNotFoundException::new);
        if (updates == null || updates.isEmpty() || !UPDATE_FIELDS.containsAll(updates.keySet())) {
            throw badRequest("Only fullName, phone and isActive can be updated; roles and credentials are immutable");
        }
        // Validate the whole update before any mutations, including strict role/status protection.
        if (updates.containsKey("isActive")) {
            if (!(updates.get("isActive") instanceof Boolean)) throw badRequest("isActive must be a JSON boolean");
            String role = user.getRole() == null ? "" : user.getRole().toLowerCase(Locale.ROOT);
            if (!Set.of("student", "teacher").contains(role)
                    || (authentication != null && user.getEmail().equalsIgnoreCase(authentication.getName()))) {
                throw new AccessDeniedException("Only other student or teacher account statuses can be changed");
            }
        }
        if (updates.containsKey("fullName")) {
            if (!(updates.get("fullName") instanceof String name) || name.isBlank() || name.length() > 100) {
                throw badRequest("fullName must contain 1–100 characters");
            }
        }
        if (updates.containsKey("phone") && updates.get("phone") != null
                && (!(updates.get("phone") instanceof String phone) || phone.length() > 50)) {
            throw badRequest("phone must be text of at most 50 characters or null");
        }
        if (updates.containsKey("fullName")) user.setFullName(((String) updates.get("fullName")).trim());
        if (updates.containsKey("phone")) user.setPhone((String) updates.get("phone"));
        if (updates.containsKey("isActive")) user.setIsActive((Boolean) updates.get("isActive"));
        return ResponseEntity.ok(AdminUserSummary.from(userRepository.save(user)));
    }

    private static ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
