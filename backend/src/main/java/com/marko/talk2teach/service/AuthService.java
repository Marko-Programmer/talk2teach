package com.marko.talk2teach.service;

import com.marko.talk2teach.dto.auth.AuthResponse;
import com.marko.talk2teach.dto.child.ChildRequest;
import com.marko.talk2teach.dto.parent.ParentRegisterRequest;
import com.marko.talk2teach.exception.ApiException;
import com.marko.talk2teach.exception.ErrorCode;
import com.marko.talk2teach.mapper.ChildMapper;
import com.marko.talk2teach.mapper.UserMapper;
import com.marko.talk2teach.model.ParentProfile;
import com.marko.talk2teach.model.Role;
import com.marko.talk2teach.model.User;
import com.marko.talk2teach.repository.ParentRepository;
import com.marko.talk2teach.repository.UserRepository;
import com.marko.talk2teach.security.JwtService;
import com.marko.talk2teach.security.PasswordPolicy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final ParentRepository parentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserMapper userMapper;
    private final ChildMapper childMapper;
    private final Clock clock;

    /**
     * FR-AUTH-01: creates a parent with children and logs them in.
     * Rules: BR-01 (e-mail), BR-02 (phone), BR-03 (password), BR-04/BR-05 (children).
     */
    @Transactional
    public AuthResponse registerParent(ParentRegisterRequest request) {
        // Business rules: formats that Bean Validation cannot check
        String phone = Phones.normalize(request.phone());
        List<String> classGroups = request.children().stream()
                .map(child -> ClassGroups.normalize(child.classGroup()))
                .toList();
        checkPhoneAndClassGroups(phone, classGroups);

        if (!PasswordPolicy.isValid(request.password())) {
            throw new ApiException(ErrorCode.PASSWORD_POLICY,
                    "BR-03: password must be 8-64 chars with at least one letter and one digit");
        }

        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(email)) {
            throw emailTaken();
        }

        // Change
        LocalDateTime now = LocalDateTime.now(clock);
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setPhone(phone);
        user.setRole(Role.PARENT);
        user.setPrivacyAcceptedAt(now);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);

        ParentProfile profile = new ParentProfile();
        profile.setUser(user);
        for (int i = 0; i < request.children().size(); i++) {
            ChildRequest child = new ChildRequest(request.children().get(i).fullName().trim(), classGroups.get(i));
            profile.getChildren().add(childMapper.toChild(child, profile));
        }

        try {
            userRepository.saveAndFlush(user);
            parentRepository.saveAndFlush(profile);
        } catch (DataIntegrityViolationException e) {
            // Two registrations with the same e-mail at the same moment: the unique index catches the second one.
            throw emailTaken();
        }
        log.info("Parent registered, userId={}", user.getId());

        // Map
        JwtService.IssuedToken token = jwtService.issue(user);
        return new AuthResponse(token.token(), token.expiresAt(), userMapper.toMeResponse(user));
    }

    private static void checkPhoneAndClassGroups(String phone, List<String> classGroups) {
        Map<String, String> errors = new LinkedHashMap<>();
        if (phone == null) {
            errors.put("phone", "must be a Ukrainian phone number, e.g. +380671234567");
        }
        for (int i = 0; i < classGroups.size(); i++) {
            if (classGroups.get(i) == null) {
                errors.put("children[" + i + "].classGroup", "must be a grade 1-12 and a letter, e.g. 7-А");
            }
        }
        if (!errors.isEmpty()) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "BR-02/BR-05: invalid phone or class group", errors);
        }
    }

    private static ApiException emailTaken() {
        return new ApiException(ErrorCode.EMAIL_TAKEN, "BR-01: e-mail is already registered");
    }
}
