package com.marko.talk2teach.service;

import com.marko.talk2teach.config.AppProperties;
import com.marko.talk2teach.dto.auth.AuthResponse;
import com.marko.talk2teach.dto.auth.ChangePasswordRequest;
import com.marko.talk2teach.dto.auth.LoginRequest;
import com.marko.talk2teach.dto.auth.MeResponse;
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

    /**
     * BCrypt hash of a random value. Checked when the e-mail is unknown, so that the answer
     * takes as long as for a real user and does not reveal which e-mails exist (BR-07).
     */
    private static final String DUMMY_HASH = "$2a$10$8VjCnbdSAk45GBARPGWC/ecgDDZvkurZzKzW/5BdF64qdnwCQLqtm";

    private final UserRepository userRepository;
    private final ParentRepository parentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final UserMapper userMapper;
    private final ChildMapper childMapper;
    private final AppProperties properties;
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

    /**
     * FR-AUTH-02: checks e-mail and password and returns a token.
     * Unknown e-mail, wrong password and inactive user get the same 401 (BR-06).
     * After maxFailedLogins wrong passwords in a row the account is locked for lockDuration (BR-07).
     * noRollbackFor: the failed-login counter must be saved even though we answer with an error.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public AuthResponse login(LoginRequest request) {
        // Load
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(email).orElse(null);
        LocalDateTime now = LocalDateTime.now(clock);

        if (user == null) {
            passwordEncoder.matches(request.password(), DUMMY_HASH);
            throw invalidCredentials();
        }

        // Business rules
        if (user.getLockedUntil() != null && user.getLockedUntil().isAfter(now)) {
            throw new ApiException(ErrorCode.ACCOUNT_LOCKED, "BR-07: account is locked until " + user.getLockedUntil());
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            registerFailedLogin(user, now);
            throw invalidCredentials();
        }
        if (!user.isActive()) {
            throw invalidCredentials();
        }

        // Change
        user.setFailedLoginCount(0);
        user.setLockedUntil(null);
        user.setLastLoginAt(now);

        // Map
        JwtService.IssuedToken token = jwtService.issue(user);
        return new AuthResponse(token.token(), token.expiresAt(), userMapper.toMeResponse(user));
    }

    /** FR-AUTH-04: the logged-in user. */
    @Transactional(readOnly = true)
    public MeResponse me(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "User not found"));
        return userMapper.toMeResponse(user);
    }

    /**
     * FR-AUTH-05, FR-AUTH-06: the user sets a new password by giving the old one.
     * Also ends the forced change after an admin set the password (BR-08).
     * A wrong old password does not count towards the login lock (BR-07 is about login only).
     */
    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        // Load
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "User not found"));

        // Business rules
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "New passwords do not match",
                    Map.of("confirmPassword", "must match newPassword"));
        }
        if (!passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw new ApiException(ErrorCode.OLD_PASSWORD_INCORRECT, "Old password is incorrect");
        }
        if (!PasswordPolicy.isValid(request.newPassword())) {
            throw new ApiException(ErrorCode.PASSWORD_POLICY,
                    "BR-03: password must be 8-64 chars with at least one letter and one digit");
        }
        if (request.newPassword().equals(request.oldPassword())) {
            throw new ApiException(ErrorCode.PASSWORD_POLICY, "BR-03: new password must differ from the old one");
        }

        // Change
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setMustChangePassword(false);
        user.setUpdatedAt(LocalDateTime.now(clock));
        log.info("Password changed, userId={}", user.getId());
    }

    private void registerFailedLogin(User user, LocalDateTime now) {
        int failures = user.getFailedLoginCount() + 1;
        if (failures >= properties.security().maxFailedLogins()) {
            user.setLockedUntil(now.plus(properties.security().lockDuration()));
            failures = 0;
            log.info("Account locked after failed logins, userId={}", user.getId());
        }
        user.setFailedLoginCount(failures);
    }

    private static ApiException invalidCredentials() {
        return new ApiException(ErrorCode.INVALID_CREDENTIALS, "Invalid e-mail or password");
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
