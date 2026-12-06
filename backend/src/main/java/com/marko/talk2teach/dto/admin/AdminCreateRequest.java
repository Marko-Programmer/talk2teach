package com.marko.talk2teach.dto.admin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** docs/05 section 4.5, FR-ADM-02. */
public record AdminCreateRequest(
        @NotBlank @Email @Size(max = 254)
        String email,

        @NotBlank @Size(min = 2, max = 100)
        String fullName
) {
}
