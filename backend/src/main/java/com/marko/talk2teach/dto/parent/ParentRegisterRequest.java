package com.marko.talk2teach.dto.parent;

import com.marko.talk2teach.dto.child.ChildRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Parent registration (docs/05 section 4.1, FR-AUTH-01).
 * Password (BR-03), phone (BR-02) and class groups (BR-05) are checked and normalised in AuthService.
 */
public record ParentRegisterRequest(
        @NotBlank @Email @Size(max = 254)
        String email,

        @NotBlank
        String password,

        @NotBlank @Size(min = 2, max = 100)
        String fullName,

        @NotBlank
        String phone,

        /* primitive, so a missing value is false and fails @AssertTrue */
        @AssertTrue
        boolean privacyAccepted,

        @NotEmpty @Size(max = 10) @Valid
        List<ChildRequest> children
) {
}
