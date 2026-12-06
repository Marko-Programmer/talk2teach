package com.marko.talk2teach.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;

import static org.assertj.core.api.Assertions.assertThat;

class TemporaryPasswordsTest {

    @RepeatedTest(200)
    @DisplayName("BR-08: temporary password has 10 chars, meets BR-03 and has no look-alike characters")
    void generate_returnsValidPasswordWithoutLookAlikes() {
        String password = TemporaryPasswords.generate();

        assertThat(password).hasSize(10);
        assertThat(PasswordPolicy.isValid(password)).isTrue();
        assertThat(password).doesNotContain("0", "O", "1", "l", "I");
    }
}
