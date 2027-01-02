package com.learnova.config;

import com.learnova.model.User;
import com.learnova.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.List;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductionAdminInitializerTest {
    private final UserRepository users = mock(UserRepository.class);
    private final PasswordEncoder encoder = mock(PasswordEncoder.class);
    private static final String EMAIL = "admin@example.test";
    private static final String PASSWORD = "long-test-password-1234";

    @Test void noCredentialsDoesNotSeedDefaultAdmin() {
        new ProductionAdminInitializer(users, encoder, "", "", false).run();
        verifyNoInteractions(users, encoder);
    }
    @Test void provisionFirstAdminWithEncodedPassword() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.empty());
        when(users.findByRole("admin")).thenReturn(List.of());
        when(encoder.encode(PASSWORD)).thenReturn("hash");
        new ProductionAdminInitializer(users, encoder, EMAIL, PASSWORD, true).run();
        verify(users).save(argThat(u -> EMAIL.equals(u.getEmail()) && "admin".equals(u.getRole()) && "hash".equals(u.getPasswordHash())));
    }
    @Test void cannotProvisionFirstAdminWithoutAdultConfirmation() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.empty());
        assertThrows(IllegalStateException.class, () -> new ProductionAdminInitializer(users, encoder, EMAIL, PASSWORD, false).run());
        verify(users, never()).save(any());
        verifyNoInteractions(encoder);
    }
    @Test void noAutomaticElevationOfExistingStudent() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(User.builder().email(EMAIL).role("student").build()));
        assertThrows(IllegalStateException.class, () -> new ProductionAdminInitializer(users, encoder, EMAIL, PASSWORD, true).run());
        verify(users, never()).save(any());
        verifyNoInteractions(encoder);
    }
    @Test void restartingDoesNotResetExistingAdminPassword() {
        when(users.findByEmail(EMAIL)).thenReturn(Optional.of(User.builder().email(EMAIL).role("admin").passwordHash("existing").build()));
        new ProductionAdminInitializer(users, encoder, EMAIL, PASSWORD, true).run();
        verify(users, never()).save(any());
        verifyNoInteractions(encoder);
    }
}
