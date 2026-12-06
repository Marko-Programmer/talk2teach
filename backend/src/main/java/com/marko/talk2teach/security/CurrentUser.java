package com.marko.talk2teach.security;

import com.marko.talk2teach.model.Role;

/**
 * The logged-in user of the current request, built from the JWT and the database.
 * Controllers get it with {@code @AuthenticationPrincipal CurrentUser me} — never from a path or body id.
 */
public record CurrentUser(Long id, Role role, boolean mustChangePassword) {
}
