package com.marko.talk2teach.security;

import com.marko.talk2teach.config.AppProperties;
import com.marko.talk2teach.model.Role;
import com.marko.talk2teach.model.User;
import com.marko.talk2teach.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminBootstrapTest {

    private static final ZoneId KYIV = ZoneId.of("Europe/Kyiv");
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-07T08:00:00Z"), KYIV);

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Test
    @DisplayName("FR-ADM-10: creates the admin from env when no admin exists")
    void run_whenNoAdminAndEnvSet_createsAdminWithMustChangePassword() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);
        when(passwordEncoder.encode("Secret123")).thenReturn("hash");

        bootstrap("  Admin@School.UA ", "Secret123").run(null);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        User admin = saved.getValue();
        assertThat(admin.getEmail()).isEqualTo("admin@school.ua");
        assertThat(admin.getPasswordHash()).isEqualTo("hash");
        assertThat(admin.getFullName()).isEqualTo(AdminBootstrap.FULL_NAME);
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(admin.isMustChangePassword()).isTrue();
        assertThat(admin.getCreatedAt()).isEqualTo(LocalDateTime.of(2026, 12, 7, 10, 0));
    }

    @Test
    @DisplayName("FR-ADM-10: does nothing when an admin already exists")
    void run_whenAdminExists_doesNothing() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(true);

        bootstrap("admin@school.ua", "Secret123").run(null);

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("FR-ADM-10: does nothing when env variables are not set")
    void run_whenEnvNotSet_doesNothing() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);

        bootstrap("", "").run(null);

        verify(userRepository, never()).save(any());
    }

    @Test
    @DisplayName("BR-03: refuses to start with a weak bootstrap password")
    void run_whenPasswordBreaksRule_throws() {
        when(userRepository.existsByRole(Role.ADMIN)).thenReturn(false);

        assertThatThrownBy(() -> bootstrap("admin@school.ua", "onlyletters").run(null))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("BR-03");
        verify(userRepository, never()).save(any());
    }

    private AdminBootstrap bootstrap(String email, String password) {
        AppProperties properties = new AppProperties(KYIV, null, null, null, null, null, null,
                new AppProperties.BootstrapAdmin(email, password));
        return new AdminBootstrap(userRepository, passwordEncoder, properties, CLOCK);
    }
}
