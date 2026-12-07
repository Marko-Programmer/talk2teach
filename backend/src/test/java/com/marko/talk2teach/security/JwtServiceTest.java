package com.marko.talk2teach.security;

import com.marko.talk2teach.config.AppProperties;
import com.marko.talk2teach.model.Role;
import com.marko.talk2teach.model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

import javax.crypto.SecretKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Issuing and checking JWTs without Spring context (docs/08 section 2). */
class JwtServiceTest {

    private static final String SECRET = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";
    private static final String OTHER_SECRET = "OTg3NjU0MzIxMGZlZGNiYTk4NzY1NDMyMTBmZWRjYmE=";
    private static final ZoneId KYIV = ZoneId.of("Europe/Kyiv");
    private static final Instant NOW = Instant.parse("2026-12-14T10:00:00Z");

    private final JwtConfig jwtConfig = new JwtConfig();

    @Test
    @DisplayName("Issued token contains user id, role, mcp flag and expires after 8 hours")
    void issue_whenValidUser_tokenHasClaimsAndExpiry() {
        Clock clock = Clock.fixed(NOW, KYIV);
        JwtService jwtService = jwtService(SECRET, clock);

        JwtService.IssuedToken issued = jwtService.issue(user(17L, Role.PARENT, true));
        Jwt jwt = decoder(SECRET, clock).decode(issued.token());

        assertThat(jwt.getSubject()).isEqualTo("17");
        assertThat(jwt.getClaimAsString(JwtService.CLAIM_ROLE)).isEqualTo("PARENT");
        assertThat(jwt.<Boolean>getClaim(JwtService.CLAIM_MUST_CHANGE_PASSWORD)).isTrue();
        assertThat(jwt.getExpiresAt()).isEqualTo(NOW.plus(Duration.ofHours(8)));
        assertThat(issued.expiresAt()).isEqualTo(LocalDateTime.of(2026, 12, 14, 20, 0));
    }

    @Test
    @DisplayName("Expired token is rejected (BR-06)")
    void decode_whenTokenExpired_throws() {
        String token = jwtService(SECRET, Clock.fixed(NOW, KYIV)).issue(user(1L, Role.TEACHER, false)).token();
        Clock nineHoursLater = Clock.fixed(NOW.plus(Duration.ofHours(9)), KYIV);

        assertThatThrownBy(() -> decoder(SECRET, nineHoursLater).decode(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Token signed with another secret is rejected")
    void decode_whenSignedWithOtherSecret_throws() {
        Clock clock = Clock.fixed(NOW, KYIV);
        String token = jwtService(OTHER_SECRET, clock).issue(user(1L, Role.ADMIN, false)).token();

        assertThatThrownBy(() -> decoder(SECRET, clock).decode(token))
                .isInstanceOf(JwtException.class);
    }

    @Test
    @DisplayName("Too short secret stops the application start")
    void secretKey_whenSecretTooShort_throws() {
        assertThatThrownBy(() -> jwtConfig.jwtSecretKey(properties("c2hvcnQ=")))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least 32");
    }

    // ===== helpers =====

    private JwtService jwtService(String secret, Clock clock) {
        AppProperties properties = properties(secret);
        SecretKey key = jwtConfig.jwtSecretKey(properties);
        return new JwtService(jwtConfig.jwtEncoder(key), properties, clock);
    }

    private JwtDecoder decoder(String secret, Clock clock) {
        return jwtConfig.jwtDecoder(jwtConfig.jwtSecretKey(properties(secret)), clock);
    }

    private static AppProperties properties(String secret) {
        AppProperties.Security security = new AppProperties.Security(secret, Duration.ofHours(8), 5, Duration.ofMinutes(15));
        return new AppProperties(KYIV, null, null, security, null, null, null, null);
    }

    private static User user(Long id, Role role, boolean mustChangePassword) {
        User user = new User();
        user.setId(id);
        user.setRole(role);
        user.setMustChangePassword(mustChangePassword);
        return user;
    }
}
