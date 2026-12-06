package com.marko.talk2teach.security;

import com.marko.talk2teach.config.AppProperties;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.time.Clock;
import java.util.Base64;

/**
 * Signs and checks JWTs with HS256 and the secret from T2T_JWT_SECRET (ADR-0006, docs/08 section 2).
 */
@Configuration
public class JwtConfig {

    /** HS256 needs a key of at least 256 bits. */
    private static final int MIN_SECRET_BYTES = 32;

    @Bean
    public SecretKey jwtSecretKey(AppProperties properties) {
        byte[] bytes;
        try {
            bytes = Base64.getDecoder().decode(properties.security().jwtSecret());
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException("T2T_JWT_SECRET must be base64 (see .env.example)", e);
        }
        if (bytes.length < MIN_SECRET_BYTES) {
            throw new IllegalStateException("T2T_JWT_SECRET must be at least " + MIN_SECRET_BYTES + " random bytes");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    public JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    @Bean
    public JwtDecoder jwtDecoder(SecretKey jwtSecretKey, Clock clock) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(jwtSecretKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        // Expiry is checked against our Clock, so tests can move time.
        JwtTimestampValidator timestampValidator = new JwtTimestampValidator();
        timestampValidator.setClock(clock);
        decoder.setJwtValidator(timestampValidator);
        return decoder;
    }
}
