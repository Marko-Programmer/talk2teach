package com.marko.talk2teach.dto.auth;

import com.marko.talk2teach.model.Role;

/** The logged-in user (docs/05 section 4.1, FR-AUTH-04). */
public record MeResponse(
        Long id,
        String email,
        String fullName,
        Role role,
        boolean mustChangePassword
) {
}
