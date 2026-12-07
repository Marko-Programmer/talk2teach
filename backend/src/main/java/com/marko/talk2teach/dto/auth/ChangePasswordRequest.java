package com.marko.talk2teach.dto.auth;

import jakarta.validation.constraints.NotBlank;

/** docs/05 section 4.1. The password rule (BR-03) is checked in AuthService. */
public record ChangePasswordRequest(
        @NotBlank
        String oldPassword,

        @NotBlank
        String newPassword,

        @NotBlank
        String confirmPassword
) {
}
