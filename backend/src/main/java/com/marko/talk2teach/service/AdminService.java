package com.marko.talk2teach.service;

import com.marko.talk2teach.dto.admin.AdminCreateRequest;
import com.marko.talk2teach.dto.admin.StaffCreatedResponse;
import com.marko.talk2teach.dto.admin.TeacherCreateRequest;
import com.marko.talk2teach.dto.teacher.TeacherProfileResponse;
import com.marko.talk2teach.dto.teacher.TeacherUpdateRequest;
import com.marko.talk2teach.dto.user.UserResponse;
import com.marko.talk2teach.exception.ApiException;
import com.marko.talk2teach.exception.ErrorCode;
import com.marko.talk2teach.mapper.TeacherMapper;
import com.marko.talk2teach.mapper.UserMapper;
import com.marko.talk2teach.model.Role;
import com.marko.talk2teach.model.TeacherProfile;
import com.marko.talk2teach.model.User;
import com.marko.talk2teach.repository.TeacherRepository;
import com.marko.talk2teach.repository.UserRepository;
import com.marko.talk2teach.security.TemporaryPasswords;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class AdminService {

    private final UserRepository userRepository;
    private final TeacherRepository teacherRepository;
    private final UserMapper userMapper;
    private final TeacherMapper teacherMapper;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    /** FR-ADM-01: creates a teacher account with a temporary password (BR-08, BR-09). */
    @Transactional
    public StaffCreatedResponse createTeacher(TeacherCreateRequest request) {
        // Business rules
        String email = normalizeEmail(request.email());
        String phone = normalizeOptionalPhone(request.phone());
        String homeroomClass = normalizeOptionalClassGroup(request.homeroomClass());
        if (homeroomClass != null && teacherRepository.existsByHomeroomClassAndUserActiveTrue(homeroomClass)) {
            throw homeroomTaken(homeroomClass);
        }
        checkEmailFree(email);

        // Change
        String temporaryPassword = TemporaryPasswords.generate();
        User user = newStaffUser(email, request.fullName(), Role.TEACHER, temporaryPassword);
        user.setPhone(phone);

        TeacherProfile profile = new TeacherProfile();
        profile.setUser(user);
        profile.setSubjects(cleanList(request.subjects()));
        profile.setClassrooms(cleanList(request.classrooms()));
        profile.setHomeroomClass(homeroomClass);

        save(user);
        teacherRepository.saveAndFlush(profile);
        log.info("Teacher account created, userId={}", user.getId());

        // Map
        return new StaffCreatedResponse(user.getId(), user.getEmail(), temporaryPassword);
    }

    /** FR-ADM-02: creates another admin account with a temporary password (BR-08). */
    @Transactional
    public StaffCreatedResponse createAdmin(AdminCreateRequest request) {
        String email = normalizeEmail(request.email());
        checkEmailFree(email);

        String temporaryPassword = TemporaryPasswords.generate();
        User user = newStaffUser(email, request.fullName(), Role.ADMIN, temporaryPassword);
        save(user);
        log.info("Admin account created, userId={}", user.getId());

        return new StaffCreatedResponse(user.getId(), user.getEmail(), temporaryPassword);
    }

    /** FR-ADM-01: admin edits a teacher. Null fields stay, lists are replaced, "" clears phone / homeroom. */
    @Transactional
    public TeacherProfileResponse updateTeacher(Long userId, TeacherUpdateRequest request) {
        // Load
        TeacherProfile profile = teacherRepository.findByUserId(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "Teacher not found"));
        User user = profile.getUser();

        // Business rules
        String phone = request.phone() == null ? user.getPhone() : normalizeOptionalPhone(request.phone());
        String homeroomClass = request.homeroomClass() == null
                ? profile.getHomeroomClass()
                : normalizeOptionalClassGroup(request.homeroomClass());
        if (homeroomClass != null
                && teacherRepository.existsByHomeroomClassAndUserActiveTrueAndIdNot(homeroomClass, profile.getId())) {
            throw homeroomTaken(homeroomClass);
        }

        // Change
        if (request.fullName() != null) {
            user.setFullName(request.fullName().trim());
        }
        user.setPhone(phone);
        profile.setHomeroomClass(homeroomClass);
        if (request.subjects() != null) {
            profile.setSubjects(cleanList(request.subjects()));
        }
        if (request.classrooms() != null) {
            profile.setClassrooms(cleanList(request.classrooms()));
        }
        user.setUpdatedAt(LocalDateTime.now(clock));

        // Map
        return teacherMapper.toTeacherProfileResponse(profile);
    }

    /**
     * FR-ADM-04: gives any user a new temporary password that must be changed at next login (BR-08).
     * Also lifts a login lock (BR-07): the user usually asks for a reset because they cannot log in.
     * An admin changes their own password via /auth/change-password instead.
     */
    @Transactional
    public StaffCreatedResponse resetPassword(Long actingAdminId, Long userId) {
        // Load
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "User not found"));

        // Business rules
        if (user.getId().equals(actingAdminId)) {
            throw new ApiException(ErrorCode.BUSINESS_RULE_VIOLATION,
                    "Use change password for your own account");
        }

        // Change
        String temporaryPassword = TemporaryPasswords.generate();
        user.setPasswordHash(passwordEncoder.encode(temporaryPassword));
        user.setMustChangePassword(true);
        user.setFailedLoginCount(0);
        user.setLockedUntil(null);
        user.setUpdatedAt(LocalDateTime.now(clock));
        log.info("Password reset by admin, userId={}", user.getId());

        // Map
        return new StaffCreatedResponse(user.getId(), user.getEmail(), temporaryPassword);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getAllUsers(Role role) {
        if (role != null) {
            return userRepository.findAllByRole(role).stream()
                    .map(userMapper::toResponse)
                    .toList();
        } else {
            return userRepository.findAll().stream()
                    .map(userMapper::toResponse)
                    .toList();
        }
    }

    @Transactional
    public String deleteUser(Long userId) {
        User user = userRepository.findById(userId).
                orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND, "User with ID " + userId + " not found"));

        userRepository.delete(user);
        return "User with ID " + userId + " was deleted successfully";
    }

    // ===== helpers =====

    private User newStaffUser(String email, String fullName, Role role, String temporaryPassword) {
        LocalDateTime now = LocalDateTime.now(clock);
        User user = new User();
        user.setEmail(email);
        user.setFullName(fullName.trim());
        user.setRole(role);
        user.setPasswordHash(passwordEncoder.encode(temporaryPassword));
        user.setMustChangePassword(true);
        user.setCreatedAt(now);
        user.setUpdatedAt(now);
        return user;
    }

    private void save(User user) {
        try {
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            // Same e-mail created at the same moment: the unique index catches the second one.
            throw emailTaken();
        }
    }

    private void checkEmailFree(String email) {
        if (userRepository.existsByEmail(email)) {
            throw emailTaken();
        }
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    /** Teachers' phone is optional (BR-02): blank means "no phone". */
    private static String normalizeOptionalPhone(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        String phone = Phones.normalize(input);
        if (phone == null) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "BR-02: invalid phone",
                    Map.of("phone", "must be a Ukrainian phone number, e.g. +380671234567"));
        }
        return phone;
    }

    /** Homeroom class is optional (BR-09): blank means "none". */
    private static String normalizeOptionalClassGroup(String input) {
        if (input == null || input.isBlank()) {
            return null;
        }
        String classGroup = ClassGroups.normalize(input);
        if (classGroup == null) {
            throw new ApiException(ErrorCode.VALIDATION_FAILED, "BR-05: invalid class group",
                    Map.of("homeroomClass", "must be a grade 1-12 and a letter, e.g. 7-А"));
        }
        return classGroup;
    }

    /** Trims every value and drops duplicates (case-insensitive), keeping the first spelling. */
    private static List<String> cleanList(List<String> values) {
        Set<String> seen = new HashSet<>();
        List<String> result = new ArrayList<>();
        for (String value : values) {
            String trimmed = value.trim();
            if (seen.add(trimmed.toLowerCase(Locale.ROOT))) {
                result.add(trimmed);
            }
        }
        return result;
    }

    private static ApiException emailTaken() {
        return new ApiException(ErrorCode.EMAIL_TAKEN, "BR-01: e-mail is already registered");
    }

    private static ApiException homeroomTaken(String classGroup) {
        return new ApiException(ErrorCode.HOMEROOM_TAKEN, "BR-09: class " + classGroup + " already has a homeroom teacher");
    }
}
