package com.marko.talk2teach.security;

import com.marko.talk2teach.config.AppProperties;
import com.marko.talk2teach.model.Role;
import com.marko.talk2teach.model.User;
import com.marko.talk2teach.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Creates the first admin on startup (FR-ADM-10, docs/06 section 5.4).
 * Runs only when the database has no admin yet and T2T_BOOTSTRAP_ADMIN_EMAIL / _PASSWORD are set.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class AdminBootstrap implements ApplicationRunner {

    static final String FULL_NAME = "Адміністратор";

    /** BR-03: 8-64 chars, at least one letter and one digit. */
    private static final Pattern PASSWORD_RULE = Pattern.compile("^(?=.*\\p{L})(?=.*\\d).{8,64}$");

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppProperties properties;
    private final Clock clock;

    @Override
    public void run(ApplicationArguments args) {
        if (userRepository.existsByRole(Role.ADMIN)) {
            return;
        }

        String email = properties.bootstrapAdmin().email();
        String password = properties.bootstrapAdmin().password();
        if (isBlank(email) || isBlank(password)) {
            log.warn("No admin account exists and T2T_BOOTSTRAP_ADMIN_EMAIL / _PASSWORD are not set");
            return;
        }
        if (!PASSWORD_RULE.matcher(password).matches()) {
            throw new IllegalStateException(
                    "T2T_BOOTSTRAP_ADMIN_PASSWORD must be 8-64 chars with at least one letter and one digit (BR-03)");
        }

        LocalDateTime now = LocalDateTime.now(clock);
        User admin = new User();
        admin.setEmail(email.trim().toLowerCase(Locale.ROOT));
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setFullName(FULL_NAME);
        admin.setRole(Role.ADMIN);
        admin.setMustChangePassword(true);
        admin.setCreatedAt(now);
        admin.setUpdatedAt(now);
        userRepository.save(admin);

        log.info("Bootstrap admin created");
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
