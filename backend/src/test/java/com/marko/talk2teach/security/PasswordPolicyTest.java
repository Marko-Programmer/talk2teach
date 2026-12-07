package com.marko.talk2teach.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class PasswordPolicyTest {

    @ParameterizedTest
    @ValueSource(strings = {"Spring2026", "abcdefg1", "Пароль123", "a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1"})
    @DisplayName("BR-03: 8-64 chars with a letter and a digit is valid")
    void isValid_whenRuleMet_returnsTrue(String password) {
        assertThat(PasswordPolicy.isValid(password)).isTrue();
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"12345678", "abcdefgh", "abc123", "a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a1a"})
    @DisplayName("BR-03: too short, too long, no letter or no digit is invalid")
    void isValid_whenRuleBroken_returnsFalse(String password) {
        assertThat(PasswordPolicy.isValid(password)).isFalse();
    }
}
