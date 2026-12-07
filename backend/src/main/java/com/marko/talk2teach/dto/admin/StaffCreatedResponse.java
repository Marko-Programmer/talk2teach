package com.marko.talk2teach.dto.admin;

/** docs/05 section 4.5. The temporary password is shown once and never stored in clear text (BR-08). */
public record StaffCreatedResponse(
        Long userId,
        String email,
        String temporaryPassword
) {
}
