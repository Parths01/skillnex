package com.learnova.config;

import com.learnova.model.User;
import com.learnova.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/** Optional first-run admin provisioning. No default privileged credentials. */
@Component
@Profile("prod")
public class ProductionAdminInitializer implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final String email;
    private final String password;
    private final boolean ageConfirmed;

    public ProductionAdminInitializer(UserRepository users, PasswordEncoder passwords,
            @Value("${bootstrap.admin.email:}") String email,
            @Value("${bootstrap.admin.password:}") String password,
            @Value("${bootstrap.admin.age-confirmed:false}") boolean ageConfirmed) {
        this.users = users;
        this.passwords = passwords;
        this.email = email;
        this.password = password;
        this.ageConfirmed = ageConfirmed;
    }

    @Override
    public void run(String... args) {
        if (email.isBlank() && password.isBlank()) return;
        if (email.isBlank() || !email.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$") || password.length() < 16
                || password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalStateException("Set a valid BOOTSTRAP_ADMIN_EMAIL and a 16–72 byte BOOTSTRAP_ADMIN_PASSWORD");
        }
        var existing = users.findByEmail(email.trim());
        if (existing.isPresent()) {
            if (!"admin".equals(existing.get().getRole())) {
                throw new IllegalStateException("Bootstrap account exists but is not an administrator");
            }
            return; // Never reset or elevate an existing account.
        }
        if (!ageConfirmed) {
            throw new IllegalStateException("Confirm the administrator is 18 or older with BOOTSTRAP_ADMIN_AGE_CONFIRMED=true");
        }
        if (!users.findByRole("admin").isEmpty()) {
            throw new IllegalStateException("Remove bootstrap credentials after initial administrator provisioning");
        }
        users.save(User.builder().email(email.trim()).fullName("Platform Administrator")
                .role("admin").passwordHash(passwords.encode(password)).isActive(true).build());
    }
}
