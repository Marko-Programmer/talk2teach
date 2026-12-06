package com.marko.talk2teach.dto.auth;

import java.time.LocalDateTime;

/** Answer of register and login (docs/05 section 4.1). {@code expiresAt} is school-local time. */
public record AuthResponse(
        String token,
        LocalDateTime expiresAt,
        MeResponse user
) {
}
