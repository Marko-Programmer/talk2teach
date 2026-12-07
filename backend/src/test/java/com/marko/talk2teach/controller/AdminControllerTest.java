package com.marko.talk2teach.controller;

import com.jayway.jsonpath.JsonPath;
import com.marko.talk2teach.model.Role;
import com.marko.talk2teach.model.TeacherProfile;
import com.marko.talk2teach.model.User;
import com.marko.talk2teach.repository.TeacherRepository;
import com.marko.talk2teach.support.IntegrationTest;
import com.marko.talk2teach.support.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Admin creates and edits staff accounts, resets passwords (FR-ADM-01, -02, -04; docs/09 TC-40…TC-42). */
@Transactional
class AdminControllerTest extends IntegrationTest {

    @Autowired
    private TeacherRepository teacherRepository;

    private User admin;
    private String adminToken;

    @BeforeEach
    void setUp() {
        admin = save(TestUsers.admin());
        adminToken = bearer(admin);
    }

    // ===== Create teacher =====

    @Test
    @DisplayName("TC-40: create teacher returns 201 with a temporary password; login with it forces a change")
    void createTeacher_whenValid_returnsTemporaryPassword() throws Exception {
        String body = """
                {"email": "Maria.Petrenko@School.UA", "fullName": "Марія Петренко", "phone": "067 123 45 67",
                 "subjects": ["Математика", " математика ", "Алгебра"], "classrooms": ["214"], "homeroomClass": "7a"}
                """;
        String response = adminPost("/admin/teachers", body)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("maria.petrenko@school.ua"))
                .andExpect(jsonPath("$.temporaryPassword").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String temporaryPassword = JsonPath.read(response, "$.temporaryPassword");

        User user = userRepository.findById(userId(response)).orElseThrow();
        assertThat(user.getRole()).isEqualTo(Role.TEACHER);
        assertThat(user.isMustChangePassword()).isTrue();
        assertThat(user.getPhone()).isEqualTo("+380671234567");
        assertThat(user.getPasswordHash()).isNotEqualTo(temporaryPassword);

        TeacherProfile profile = teacherRepository.findByUserId(user.getId()).orElseThrow();
        assertThat(profile.getSubjects()).containsExactly("Математика", "Алгебра");
        assertThat(profile.getClassrooms()).containsExactly("214");
        assertThat(profile.getHomeroomClass()).isEqualTo("7-А");

        mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "maria.petrenko@school.ua", "password": "%s"}
                                """.formatted(temporaryPassword)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.mustChangePassword").value(true));
    }

    @Test
    @DisplayName("TC-41: homeroom class already led by an active teacher returns 409 HOMEROOM_TAKEN")
    void createTeacher_whenHomeroomTaken_returns409() throws Exception {
        teacher("7-А", true);

        adminPost("/admin/teachers", teacherBody("new.teacher@school.ua", "7-А"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("HOMEROOM_TAKEN"));
    }

    @Test
    @DisplayName("BR-09: homeroom class of a deactivated teacher may be given to a new one")
    void createTeacher_whenHomeroomTeacherInactive_returns201() throws Exception {
        teacher("7-А", false);

        adminPost("/admin/teachers", teacherBody("new.teacher@school.ua", "7-А"))
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("BR-01: e-mail already used returns 409 EMAIL_TAKEN")
    void createTeacher_whenEmailTaken_returns409() throws Exception {
        User existing = TestUsers.parent();
        existing.setEmail("taken@school.ua");
        save(existing);

        adminPost("/admin/teachers", teacherBody("TAKEN@school.ua", null))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("EMAIL_TAKEN"));
    }

    @Test
    @DisplayName("BR-09: teacher without subjects returns 400 VALIDATION_FAILED")
    void createTeacher_whenNoSubjects_returns400() throws Exception {
        String body = """
                {"email": "t@school.ua", "fullName": "Марія Петренко", "subjects": [], "classrooms": ["214"]}
                """;
        adminPost("/admin/teachers", body)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.errors.subjects").exists());
    }

    // ===== Create admin =====

    @Test
    @DisplayName("FR-ADM-02: create admin returns 201; the new admin must change the password")
    void createAdmin_whenValid_returns201() throws Exception {
        String response = adminPost("/admin/admins", """
                        {"email": "deputy@school.ua", "fullName": "Заступник Директора"}
                        """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.temporaryPassword").isNotEmpty())
                .andReturn().getResponse().getContentAsString();

        User admin = userRepository.findById(userId(response)).orElseThrow();
        assertThat(admin.getRole()).isEqualTo(Role.ADMIN);
        assertThat(admin.isMustChangePassword()).isTrue();
    }

    // ===== Update teacher =====

    @Test
    @DisplayName("FR-ADM-01: edit teacher replaces lists, keeps own homeroom and clears phone with \"\"")
    void updateTeacher_whenValid_returnsProfile() throws Exception {
        TeacherProfile profile = teacher("7-А", true);
        profile.getUser().setPhone("+380671234567");

        adminPatch("/admin/teachers/" + profile.getUser().getId(), """
                        {"fullName": "Нове Ім'я", "phone": "", "subjects": ["Фізика"], "homeroomClass": "7-А"}
                        """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Нове Ім'я"))
                .andExpect(jsonPath("$.phone").doesNotExist())
                .andExpect(jsonPath("$.subjects[0]").value("Фізика"))
                .andExpect(jsonPath("$.classrooms[0]").value("101"))
                .andExpect(jsonPath("$.homeroomClass").value("7-А"));
    }

    @Test
    @DisplayName("TC-41: edit teacher to a homeroom class led by another teacher returns 409")
    void updateTeacher_whenHomeroomTakenByOther_returns409() throws Exception {
        teacher("7-А", true);
        TeacherProfile other = teacher("8-Б", true);

        adminPatch("/admin/teachers/" + other.getUser().getId(), """
                        {"homeroomClass": "7-А"}
                        """)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("HOMEROOM_TAKEN"));
    }

    @Test
    @DisplayName("Edit a user who is not a teacher returns 404 NOT_FOUND")
    void updateTeacher_whenNotATeacher_returns404() throws Exception {
        User parent = save(TestUsers.parent());

        adminPatch("/admin/teachers/" + parent.getId(), "{}")
                .andExpect(status().isNotFound());
    }

    // ===== Reset password (US-11) =====

    @Test
    @DisplayName("TC-42: reset password: old one fails, temporary works and must be changed; lock is lifted")
    void resetPassword_whenValid_replacesPasswordAndUnlocks() throws Exception {
        User user = TestUsers.parent();
        user.setFailedLoginCount(5);
        user.setLockedUntil(LocalDateTime.now().plusYears(1));
        save(user);

        String response = adminPost("/admin/users/" + user.getId() + "/reset-password", "")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(user.getId()))
                .andExpect(jsonPath("$.email").value(user.getEmail()))
                .andReturn().getResponse().getContentAsString();
        String temporaryPassword = JsonPath.read(response, "$.temporaryPassword");

        login(user.getEmail(), TestUsers.PASSWORD).andExpect(status().isUnauthorized());
        login(user.getEmail(), temporaryPassword)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.mustChangePassword").value(true));
    }

    @Test
    @DisplayName("FR-ADM-04: admin cannot reset their own password (uses change password instead)")
    void resetPassword_whenOwnAccount_returns400() throws Exception {
        adminPost("/admin/users/" + admin.getId() + "/reset-password", "")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BUSINESS_RULE_VIOLATION"));
    }

    @Test
    @DisplayName("FR-ADM-04: reset password of an unknown user returns 404 NOT_FOUND")
    void resetPassword_whenUserUnknown_returns404() throws Exception {
        adminPost("/admin/users/999999/reset-password", "")
                .andExpect(status().isNotFound());
    }

    private ResultActions login(String email, String password) throws Exception {
        return mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"email": "%s", "password": "%s"}
                        """.formatted(email, password)));
    }

    // ===== helpers =====

    private TeacherProfile teacher(String homeroomClass, boolean active) {
        User user = TestUsers.teacher();
        user.setActive(active);
        save(user);

        TeacherProfile profile = new TeacherProfile();
        profile.setUser(user);
        profile.setSubjects(List.of("Математика"));
        profile.setClassrooms(List.of("101"));
        profile.setHomeroomClass(homeroomClass);
        return teacherRepository.saveAndFlush(profile);
    }

    private static Long userId(String response) {
        return ((Number) JsonPath.read(response, "$.userId")).longValue();
    }

    private static String teacherBody(String email, String homeroomClass) {
        String homeroom = homeroomClass == null ? "null" : "\"" + homeroomClass + "\"";
        return """
                {"email": "%s", "fullName": "Марія Петренко", "subjects": ["Математика"],
                 "classrooms": ["214"], "homeroomClass": %s}
                """.formatted(email, homeroom);
    }

    private ResultActions adminPost(String path, String body) throws Exception {
        return mockMvc.perform(post(path).header(HttpHeaders.AUTHORIZATION, adminToken)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions adminPatch(String path, String body) throws Exception {
        return mockMvc.perform(patch(path).header(HttpHeaders.AUTHORIZATION, adminToken)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
