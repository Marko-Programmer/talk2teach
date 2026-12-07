package com.marko.talk2teach.dto.auth;

import jakarta.validation.constraints.NotBlank;

/** docs/05 section 4.1. Wrong values give 401 INVALID_CREDENTIALS, not a field error. */
public record LoginRequest(
        @NotBlank(message = "Email is required")
        String email,

        @NotBlank(message = "Password is required")
        String password
) {}
