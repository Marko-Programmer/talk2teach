package com.marko.talk2teach.security;

import com.marko.talk2teach.config.AppProperties;
import com.marko.talk2teach.model.User;
import com.marko.talk2teach.support.IntegrationTest;
import com.marko.talk2teach.support.TestUsers;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.util.Base64;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Token checks and filters of the running application (docs/08 sections 2-4).
 * Which role may call which endpoint is tested in {@link AuthorizationMatrixTest}.
 * Each test runs in a transaction that is rolled back afterwards.
 */
@Transactional
class SecurityConfigTest extends IntegrationTest {

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private AppProperties properties;

    @Autowired
    private Clock clock;

    @Test
    @DisplayName("Admin with a valid token calling an admin endpoint gets 200")
    void adminEndpoint_withAdminToken_returns200() throws Exception {
        User admin = save(TestUsers.admin());

        mockMvc.perform(get("/admin/users").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("TC-SEC-03: broken token returns 401 UNAUTHENTICATED")
    void request_withBrokenToken_returns401() throws Exception {
        expectUnauthenticated("Bearer not-a-jwt");
    }

    @Test
    @DisplayName("TC-SEC-03: expired token returns 401 UNAUTHENTICATED")
    void request_withExpiredToken_returns401() throws Exception {
        User admin = save(TestUsers.admin());
        // Issued 9 hours ago; tokens live 8 hours.
        Clock past = Clock.offset(clock, Duration.ofHours(-9));
        String token = new JwtService(jwtEncoder, properties, past).issue(admin).token();

        expectUnauthenticated("Bearer " + token);
    }

    @Test
    @DisplayName("TC-SEC-03: token signed with another secret returns 401 UNAUTHENTICATED")
    void request_withTokenSignedByOtherKey_returns401() throws Exception {
        User admin = save(TestUsers.admin());
        byte[] otherSecret = "another-secret-another-secret-32".getBytes(StandardCharsets.UTF_8);
        JwtEncoder otherEncoder = new JwtConfig().jwtEncoder(new SecretKeySpec(otherSecret, "HmacSHA256"));
        String token = new JwtService(otherEncoder, properties, clock).issue(admin).token();

        expectUnauthenticated("Bearer " + token);
    }

    @Test
    @DisplayName("TC-SEC-03: parent token with role changed to ADMIN returns 401 UNAUTHENTICATED")
    void request_withTamperedRole_returns401() throws Exception {
        User parent = save(TestUsers.parent());
        String[] parts = jwtService.issue(parent).token().split("\\.");
        Base64.Decoder decoder = Base64.getUrlDecoder();
        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String payload = new String(decoder.decode(parts[1]), StandardCharsets.UTF_8)
                .replace("\"PARENT\"", "\"ADMIN\"");
        String tampered = parts[0] + "." + encoder.encodeToString(payload.getBytes(StandardCharsets.UTF_8))
                + "." + parts[2];

        expectUnauthenticated("Bearer " + tampered);
    }

    @Test
    @DisplayName("Deactivated user is rejected at once, even with a valid token (ADR-0006)")
    void request_whenUserDeactivated_returns401() throws Exception {
        User admin = save(TestUsers.admin());
        String token = bearer(admin);
        admin.setActive(false);
        save(admin);

        expectUnauthenticated(token);
    }

    @Test
    @DisplayName("User who must change the password gets 403 PASSWORD_CHANGE_REQUIRED (BR-08)")
    void request_whenPasswordChangeRequired_returns403() throws Exception {
        User admin = TestUsers.admin();
        admin.setMustChangePassword(true);
        save(admin);

        mockMvc.perform(get("/admin/users").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("PASSWORD_CHANGE_REQUIRED"));
    }

    @Test
    @DisplayName("User who must change the password may still call /auth/me (BR-08)")
    void authMe_whenPasswordChangeRequired_isNotBlocked() throws Exception {
        User admin = TestUsers.admin();
        admin.setMustChangePassword(true);
        save(admin);

        // /auth/me is implemented in a later task, so today it answers 404 — but not 403.
        mockMvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(admin)))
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

    private void expectUnauthenticated(String authorizationHeader) throws Exception {
        mockMvc.perform(get("/admin/users").header(HttpHeaders.AUTHORIZATION, authorizationHeader))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }
}
