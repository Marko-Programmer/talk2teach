package com.marko.talk2teach.service;

import com.marko.talk2teach.dto.auth.ChangePasswordRequest;
import com.marko.talk2teach.exception.ApiException;
import com.marko.talk2teach.exception.ErrorCode;
import com.marko.talk2teach.model.User;
import com.marko.talk2teach.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {

        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "New passwords do not match",
                    Map.of("confirmPassword", "must match newPassword"));
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "User with id " + userId + " does not exist"));

        if (!passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw new ApiException(ErrorCode.OLD_PASSWORD_INCORRECT, "Old password is incorrect");
        }

        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new ApiException(ErrorCode.PASSWORD_POLICY, "New password must differ from the old one");
        }

        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setUpdatedAt(LocalDateTime.now(clock));
        userRepository.save(user);
    }
}
