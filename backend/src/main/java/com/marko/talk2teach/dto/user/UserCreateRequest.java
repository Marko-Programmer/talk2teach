package com.marko.talk2teach.dto.user;

import com.marko.talk2teach.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record UserCreateRequest(
        @NotBlank
        @Email
        @Size(max = 254)
        String email,

        @NotBlank
        @Size(min = 4)
        String password,

        @NotBlank
        @Size(max = 100)
        String fullName,

        @NotNull
        Role role
) {}
