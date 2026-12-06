package com.marko.talk2teach.support;

import com.marko.talk2teach.model.Role;
import com.marko.talk2teach.model.User;

import java.time.LocalDateTime;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Builds users for tests (not saved). Each user gets a unique e-mail,
 * so tests can create as many as they need. Change fields with setters before saving.
 */
public final class TestUsers {

    /** Plain password of every test user. */
    public static final String PASSWORD = "Test1234!";

    /** BCrypt hash of {@link #PASSWORD} (same as in the dev seed). */
    public static final String PASSWORD_HASH = "$2a$10$FrSco/EOwLYb9cDbvPFmOecTLtcbFI.h/NvjTHmC65A4qSrnMnii6";

    private static final AtomicInteger COUNTER = new AtomicInteger();

    private TestUsers() {
    }

    public static User admin() {
        return user(Role.ADMIN);
    }

    public static User teacher() {
        return user(Role.TEACHER);
    }

    public static User parent() {
        return user(Role.PARENT);
    }

    public static User user(Role role) {
        int number = COUNTER.incrementAndGet();
        LocalDateTime now = LocalDateTime.of(2026, 12, 1, 9, 0);

        User user = new User();
        user.setEmail(role.name().toLowerCase() + number + "@test.ua");
        user.setPasswordHash(PASSWORD_HASH);
        user.setFullName("Test " + role.name() + " " + number);
        user.setRole(role);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        return user;
    }
}
