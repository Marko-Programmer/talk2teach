package com.marko.talk2teach.security;

import com.marko.talk2teach.model.User;
import com.marko.talk2teach.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Security rules on the running application (docs/08 section 3).
 * Uses the local dev database with the test users from R__dev_seed.sql.
 * Changes to users are made inside @Transactional tests and rolled back afterwards.
 */
@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTest {

    private static final String ADMIN_EMAIL = "admin@talk2teach.test";
    private static final String PARENT_EMAIL = "parent1@talk2teach.test";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private UserRepository userRepository;

    @Test
    @DisplayName("Request without token returns 401 UNAUTHENTICATED")
    void request_withoutToken_returns401() throws Exception {
        mockMvc.perform(get("/admin/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    @DisplayName("Request with a broken token returns 401 UNAUTHENTICATED")
    void request_withBrokenToken_returns401() throws Exception {
        mockMvc.perform(get("/admin/users").header(HttpHeaders.AUTHORIZATION, "Bearer not-a-jwt"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    @DisplayName("Parent calling an admin endpoint gets 403 FORBIDDEN")
    void adminEndpoint_withParentToken_returns403() throws Exception {
        mockMvc.perform(get("/admin/users").header(HttpHeaders.AUTHORIZATION, bearer(PARENT_EMAIL)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    @DisplayName("Admin calling an admin endpoint gets 200")
    void adminEndpoint_withAdminToken_returns200() throws Exception {
        mockMvc.perform(get("/admin/users").header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_EMAIL)))
                .andExpect(status().isOk());
    }

    @Test
    @Transactional
    @DisplayName("Deactivated user is rejected at once, even with a valid token (ADR-0006)")
    void request_whenUserDeactivated_returns401() throws Exception {
        String token = bearer(ADMIN_EMAIL);
        User admin = user(ADMIN_EMAIL);
        admin.setActive(false);
        userRepository.saveAndFlush(admin);

        mockMvc.perform(get("/admin/users").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    @Transactional
    @DisplayName("User who must change the password gets 403 PASSWORD_CHANGE_REQUIRED (BR-08)")
    void request_whenPasswordChangeRequired_returns403() throws Exception {
        User admin = user(ADMIN_EMAIL);
        admin.setMustChangePassword(true);
        userRepository.saveAndFlush(admin);

        mockMvc.perform(get("/admin/users").header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_EMAIL)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
    }

    @Test
    @Transactional
    @DisplayName("User who must change the password may still call /auth/me (BR-08)")
    void authMe_whenPasswordChangeRequired_isNotBlocked() throws Exception {
        User admin = user(ADMIN_EMAIL);
        admin.setMustChangePassword(true);
        userRepository.saveAndFlush(admin);

        // /auth/me is implemented in a later task, so today it answers 404 — but not 403.
        mockMvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(ADMIN_EMAIL)))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("CORS allows the frontend origin")
    void cors_fromFrontendOrigin_isAllowed() throws Exception {
        mockMvc.perform(options("/admin/users")
                        .header(HttpHeaders.ORIGIN, "http://localhost:4200")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"));
    }

    @Test
    @DisplayName("CORS rejects other origins")
    void cors_fromOtherOrigin_isRejected() throws Exception {
        mockMvc.perform(options("/admin/users")
                        .header(HttpHeaders.ORIGIN, "https://evil.example")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
                .andExpect(status().isForbidden());
    }

    // ===== helpers =====

    private User user(String email) {
        return userRepository.findByEmail(email).orElseThrow();
    }

    private String bearer(String email) {
        return "Bearer " + jwtService.issue(user(email)).token();
    }
}
