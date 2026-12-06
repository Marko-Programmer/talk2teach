package com.marko.talk2teach.dto.child;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** BR-04 (name), BR-05 (class group, normalised in the service). */
public record ChildRequest(
        @NotBlank @Size(min = 2, max = 100)
        String fullName,

        @NotBlank
        String classGroup
) {
}
