package com.marko.talk2teach.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class PhonesTest {

    @ParameterizedTest
    @ValueSource(strings = {"+380671234567", "380671234567", "0671234567", "+38 (067) 123-45-67", " 067 123 45 67 "})
    @DisplayName("BR-02: Ukrainian phone is normalised to +380XXXXXXXXX")
    void normalize_whenValid_returnsPlus380Form(String input) {
        assertThat(Phones.normalize(input)).isEqualTo("+380671234567");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"067123456", "06712345678", "+48671234567", "phone", "+380 67 123 45 6x"})
    @DisplayName("BR-02: invalid phone returns null")
    void normalize_whenInvalid_returnsNull(String input) {
        assertThat(Phones.normalize(input)).isNull();
    }
}
