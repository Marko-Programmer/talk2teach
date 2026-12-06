package com.marko.talk2teach.controller;

import com.marko.talk2teach.model.Child;
import com.marko.talk2teach.model.ParentProfile;
import com.marko.talk2teach.model.Role;
import com.marko.talk2teach.model.User;
import com.marko.talk2teach.repository.ParentRepository;
import com.marko.talk2teach.support.IntegrationTest;
import com.marko.talk2teach.support.TestUsers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Register, login, /auth/me and change password (FR-AUTH-01, -02, -04, -05, -06; docs/09 TC-01…TC-09). */
@Transactional
class AuthControllerTest extends IntegrationTest {

    @Autowired
    private ParentRepository parentRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    /** School time zone (Europe/Kyiv) — the same clock the application uses. */
    @Autowired
    private Clock clock;

    @Test
    @DisplayName("TC-01: valid registration returns 201 with token; parent, children and hashed password are saved")
    void registerParent_whenValid_createsParentAndReturnsToken() throws Exception {
        register(request("Olena.Koval@Gmail.com", "Spring2026", "067 123 45 67", true, "7a"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.expiresAt").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("olena.koval@gmail.com"))
                .andExpect(jsonPath("$.user.fullName").value("Олена Коваль"))
                .andExpect(jsonPath("$.user.role").value("PARENT"))
                .andExpect(jsonPath("$.user.mustChangePassword").value(false))
                .andExpect(jsonPath("$.user.password").doesNotExist())
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist());

        User user = userRepository.findByEmail("olena.koval@gmail.com").orElseThrow();
        assertThat(user.getRole()).isEqualTo(Role.PARENT);
        assertThat(user.getPhone()).isEqualTo("+380671234567");
        assertThat(user.getPrivacyAcceptedAt()).isNotNull();
        assertThat(user.getPasswordHash()).isNotEqualTo("Spring2026");
        assertThat(passwordEncoder.matches("Spring2026", user.getPasswordHash())).isTrue();

        ParentProfile profile = parentRepository.findByUserId(user.getId()).orElseThrow();
        assertThat(profile.getChildren()).extracting(Child::getFullName, Child::getClassGroup)
                .containsExactly(tuple("Іван Коваль", "7-А"));
    }

    @Test
    @DisplayName("TC-02: e-mail already used (different case) returns 409 EMAIL_TAKEN")
    void registerParent_whenEmailTakenInOtherCase_returns409() throws Exception {
        User existing = TestUsers.parent();
        existing.setEmail("olena.koval@gmail.com");
        save(existing);

        register(request("OLENA.KOVAL@gmail.com", "Spring2026", "0671234567", true, "7-А"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
    }

    @Test
    @DisplayName("TC-03: class group 13-А returns 400 VALIDATION_FAILED for that child")
    void registerParent_whenClassGroupInvalid_returns400() throws Exception {
        register(request("olena@gmail.com", "Spring2026", "0671234567", true, "13-А"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors['children[0].classGroup']").exists());
    }

    @Test
    @DisplayName("TC-04: weak password 12345678 returns 400 PASSWORD_POLICY")
    void registerParent_whenPasswordWeak_returns400() throws Exception {
        register(request("olena@gmail.com", "12345678", "0671234567", true, "7-А"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PASSWORD_POLICY"));
    }

    @Test
    @DisplayName("TC-05: without privacy consent returns 400 VALIDATION_FAILED")
    void registerParent_whenPrivacyNotAccepted_returns400() throws Exception {
        register(request("olena@gmail.com", "Spring2026", "0671234567", false, "7-А"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.privacyAccepted").exists());
    }

    @Test
    @DisplayName("BR-02: invalid phone returns 400 VALIDATION_FAILED for phone")
    void registerParent_whenPhoneInvalid_returns400() throws Exception {
        register(request("olena@gmail.com", "Spring2026", "12345", true, "7-А"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.phone").exists());
    }

    @Test
    @DisplayName("FR-AUTH-01: registration without children returns 400 VALIDATION_FAILED")
    void registerParent_whenNoChildren_returns400() throws Exception {
        String body = """
                {"email": "olena@gmail.com", "password": "Spring2026", "fullName": "Олена Коваль",
                 "phone": "0671234567", "privacyAccepted": true, "children": []}
                """;
        mockMvc.perform(post("/auth/register-parent").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.children").exists());
    }

    // ===== Login (US-02) =====

    @Test
    @DisplayName("TC-06: correct password returns 200 with token, resets failures and sets lastLoginAt")
    void login_whenCorrect_returnsToken() throws Exception {
        User user = TestUsers.parent();
        user.setFailedLoginCount(3);
        save(user);

        login(user.getEmail().toUpperCase(), TestUsers.PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.id").value(user.getId()))
                .andExpect(jsonPath("$.user.role").value("PARENT"));

        User saved = userRepository.findById(user.getId()).orElseThrow();
        assertThat(saved.getFailedLoginCount()).isZero();
        assertThat(saved.getLastLoginAt()).isNotNull();
    }

    @Test
    @DisplayName("TC-06: wrong password, unknown e-mail and inactive user get the same 401 body")
    void login_whenWrongPasswordUnknownEmailOrInactive_returnsSame401() throws Exception {
        User user = save(TestUsers.parent());
        User inactive = TestUsers.teacher();
        inactive.setActive(false);
        save(inactive);

        String wrongPassword = login(user.getEmail(), "Wrong1234").andReturn().getResponse().getContentAsString();
        String unknownEmail = login("nobody@test.ua", "Wrong1234").andReturn().getResponse().getContentAsString();
        String inactiveUser = login(inactive.getEmail(), TestUsers.PASSWORD).andReturn().getResponse().getContentAsString();

        assertThat(withoutTimestamp(wrongPassword))
                .contains("\"code\":\"INVALID_CREDENTIALS\"")
                .isEqualTo(withoutTimestamp(unknownEmail))
                .isEqualTo(withoutTimestamp(inactiveUser));
    }

    @Test
    @DisplayName("TC-07: after 5 wrong passwords even the correct one gets 423 until the lock ends")
    void login_after5Failures_isLockedFor15Minutes() throws Exception {
        User user = save(TestUsers.parent());

        for (int i = 0; i < 5; i++) {
            login(user.getEmail(), "Wrong1234").andExpect(status().isUnauthorized());
        }
        login(user.getEmail(), TestUsers.PASSWORD)
                .andExpect(status().isLocked())
                .andExpect(jsonPath("$.code").value("ACCOUNT_LOCKED"));

        User locked = userRepository.findById(user.getId()).orElseThrow();
        assertThat(locked.getLockedUntil())
                .isBetween(LocalDateTime.now(clock).plusMinutes(14), LocalDateTime.now(clock).plusMinutes(16));

        // 15 minutes later: the lock is over
        locked.setLockedUntil(LocalDateTime.now(clock).minusMinutes(1));
        save(locked);
        login(user.getEmail(), TestUsers.PASSWORD).andExpect(status().isOk());
    }

    @Test
    @DisplayName("BR-07: 4 wrong passwords do not lock the account")
    void login_after4Failures_isNotLocked() throws Exception {
        User user = save(TestUsers.parent());

        for (int i = 0; i < 4; i++) {
            login(user.getEmail(), "Wrong1234").andExpect(status().isUnauthorized());
        }
        login(user.getEmail(), TestUsers.PASSWORD).andExpect(status().isOk());
    }

    // ===== /auth/me =====

    @Test
    @DisplayName("FR-AUTH-04: /auth/me returns the user from the token")
    void me_withToken_returnsCurrentUser() throws Exception {
        User user = save(TestUsers.teacher());

        mockMvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId()))
                .andExpect(jsonPath("$.email").value(user.getEmail()))
                .andExpect(jsonPath("$.fullName").value(user.getFullName()))
                .andExpect(jsonPath("$.role").value("TEACHER"))
                .andExpect(jsonPath("$.mustChangePassword").value(false));
    }

    @Test
    @DisplayName("TC-08: /auth/me works while the password must be changed")
    void me_whenPasswordChangeRequired_returns200() throws Exception {
        User user = TestUsers.teacher();
        user.setMustChangePassword(true);
        save(user);

        mockMvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(user)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mustChangePassword").value(true));
    }

    // ===== Change password (US-03) =====

    @Test
    @DisplayName("TC-09: valid change returns 204; old password no longer works, new one does")
    void changePassword_whenValid_returns204AndReplacesPassword() throws Exception {
        User user = save(TestUsers.parent());

        changePassword(user, TestUsers.PASSWORD, "NewSecret2026", "NewSecret2026")
                .andExpect(status().isNoContent());

        login(user.getEmail(), TestUsers.PASSWORD).andExpect(status().isUnauthorized());
        login(user.getEmail(), "NewSecret2026").andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-09: wrong old password returns 400 OLD_PASSWORD_INCORRECT")
    void changePassword_whenOldPasswordWrong_returns400() throws Exception {
        User user = save(TestUsers.parent());

        changePassword(user, "Wrong1234", "NewSecret2026", "NewSecret2026")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("OLD_PASSWORD_INCORRECT"));
    }

    @Test
    @DisplayName("TC-09: new password equal to the old one returns 400 PASSWORD_POLICY")
    void changePassword_whenSameAsOld_returns400() throws Exception {
        User user = save(TestUsers.parent());

        changePassword(user, TestUsers.PASSWORD, TestUsers.PASSWORD, TestUsers.PASSWORD)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PASSWORD_POLICY"));
    }

    @Test
    @DisplayName("BR-03: weak new password returns 400 PASSWORD_POLICY")
    void changePassword_whenNewPasswordWeak_returns400() throws Exception {
        User user = save(TestUsers.parent());

        changePassword(user, TestUsers.PASSWORD, "12345678", "12345678")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("PASSWORD_POLICY"));
    }

    @Test
    @DisplayName("FR-AUTH-05: confirmation that does not match returns 400 VALIDATION_FAILED")
    void changePassword_whenConfirmDiffers_returns400() throws Exception {
        User user = save(TestUsers.parent());

        changePassword(user, TestUsers.PASSWORD, "NewSecret2026", "Other2026")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.confirmPassword").exists());
    }

    @Test
    @DisplayName("TC-08, BR-08: after the forced change the same token may call other endpoints again")
    void changePassword_whenForced_unblocksOtherEndpoints() throws Exception {
        User admin = TestUsers.admin();
        admin.setMustChangePassword(true);
        save(admin);
        String token = bearer(admin);

        mockMvc.perform(get("/admin/users").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));

        changePassword(admin, TestUsers.PASSWORD, "NewSecret2026", "NewSecret2026")
                .andExpect(status().isNoContent());

        assertThat(userRepository.findById(admin.getId()).orElseThrow().isMustChangePassword()).isFalse();
        mockMvc.perform(get("/admin/users").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk());
    }

    private ResultActions changePassword(User user, String oldPassword, String newPassword, String confirm)
            throws Exception {
        String body = """
                {"oldPassword": "%s", "newPassword": "%s", "confirmPassword": "%s"}
                """.formatted(oldPassword, newPassword, confirm);
        return mockMvc.perform(post("/auth/change-password")
                .header(HttpHeaders.AUTHORIZATION, bearer(user))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ResultActions login(String email, String password) throws Exception {
        String body = """
                {"email": "%s", "password": "%s"}
                """.formatted(email, password);
        return mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    /** The error body has a timestamp; everything else must be identical. */
    private static String withoutTimestamp(String body) {
        return body.replaceAll("\"timestamp\":\"[^\"]*\"", "");
    }

    private ResultActions register(String body) throws Exception {
        return mockMvc.perform(post("/auth/register-parent").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private static String request(String email, String password, String phone, boolean privacy, String classGroup) {
        return """
                {
                  "email": "%s",
                  "password": "%s",
                  "fullName": "Олена Коваль",
                  "phone": "%s",
                  "privacyAccepted": %s,
                  "children": [ { "fullName": "Іван Коваль", "classGroup": "%s" } ]
                }
                """.formatted(email, password, phone, privacy, classGroup);
    }
}
