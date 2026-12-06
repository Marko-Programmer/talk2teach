package com.marko.talk2teach.dto.admin;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * docs/05 section 4.5, FR-ADM-01, BR-09.
 * Phone (BR-02) and homeroom class (BR-05) are optional and normalised in AdminService.
 */
public record TeacherCreateRequest(
        @NotBlank @Email @Size(max = 254)
        String email,

        @NotBlank @Size(min = 2, max = 100)
        String fullName,

        String phone,

        @NotEmpty @Size(max = 10)
        List<@NotBlank @Size(max = 50) String> subjects,

        @NotEmpty @Size(max = 5)
        List<@NotBlank @Size(max = 20) String> classrooms,

        String homeroomClass
) {
}
