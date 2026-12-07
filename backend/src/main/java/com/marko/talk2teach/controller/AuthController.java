package com.marko.talk2teach.controller;

import com.marko.talk2teach.dto.auth.AuthResponse;
import com.marko.talk2teach.dto.auth.ChangePasswordRequest;
import com.marko.talk2teach.dto.auth.LoginRequest;
import com.marko.talk2teach.dto.auth.MeResponse;
import com.marko.talk2teach.dto.parent.ParentRegisterRequest;
import com.marko.talk2teach.security.CurrentUser;
import com.marko.talk2teach.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Auth endpoints (docs/05 section 3.1). */
@RestController
@RequestMapping("/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/register-parent")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registerParent(@Valid @RequestBody ParentRegisterRequest request) {
        return authService.registerParent(request);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /** Works also while the user must change the password (BR-08). */
    @GetMapping("/me")
    public MeResponse me(@AuthenticationPrincipal CurrentUser me) {
        return authService.me(me.id());
    }

    /** Works also while the user must change the password (BR-08); afterwards everything is allowed again. */
    @PostMapping("/change-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal CurrentUser me,
                               @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(me.id(), request);
    }
}
