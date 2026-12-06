package com.marko.talk2teach.controller;

import com.marko.talk2teach.dto.auth.AuthResponse;
import com.marko.talk2teach.dto.parent.ParentRegisterRequest;
import com.marko.talk2teach.service.AuthService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Public auth endpoints (docs/05 section 3.1). */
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
}
