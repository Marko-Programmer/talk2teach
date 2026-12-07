package com.marko.talk2teach.security;

import com.marko.talk2teach.config.AppProperties;
import com.marko.talk2teach.model.User;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;

/**
 * Issues access tokens. Claims (docs/08 section 2): sub = user id, role, mcp = must change password, iat, exp.
 * Checking incoming tokens is done by Spring Security with the JwtDecoder from {@link JwtConfig}.
 */
@Service
@RequiredArgsConstructor
public class JwtService {

    public static final String CLAIM_ROLE = "role";
    public static final String CLAIM_MUST_CHANGE_PASSWORD = "mcp";

    private final JwtEncoder jwtEncoder;
    private final AppProperties properties;
    private final Clock clock;

    public IssuedToken issue(User user) {
        Instant now = clock.instant();
        Instant expiresAt = now.plus(properties.security().jwtTtl());

        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(String.valueOf(user.getId()))
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(CLAIM_ROLE, user.getRole().name())
                .claim(CLAIM_MUST_CHANGE_PASSWORD, user.isMustChangePassword())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();

        String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(token, LocalDateTime.ofInstant(expiresAt, clock.getZone()));
    }

    /** The token and its expiry in school-local time (for AuthResponse.expiresAt). */
    public record IssuedToken(String token, LocalDateTime expiresAt) {
    }
}
