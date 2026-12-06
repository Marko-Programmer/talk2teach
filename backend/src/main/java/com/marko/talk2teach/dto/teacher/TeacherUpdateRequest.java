package com.marko.talk2teach.dto.teacher;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * docs/05 section 4.2. All fields optional: null = unchanged; lists replace the whole collection;
 * an empty string clears phone or homeroomClass.
 */
public record TeacherUpdateRequest(
        @Size(min = 2, max = 100)
        String fullName,

        String phone,

        @Size(min = 1, max = 10)
        List<@NotBlank @Size(max = 50) String> subjects,

        @Size(min = 1, max = 5)
        List<@NotBlank @Size(max = 20) String> classrooms,

        String homeroomClass
) {
}
