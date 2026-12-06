package com.marko.talk2teach.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;

class ClassGroupsTest {

    @ParameterizedTest(name = "\"{0}\" -> {1}")
    @CsvSource({
            "7-А, 7-А",
            "7a, 7-А",
            "7-a, 7-А",
            "' 7 - а ', 7-А",
            "11б, 11-Б",
            "1-ї, 1-Ї",
            "12-C, 12-С"
    })
    @DisplayName("TC-03, BR-05: class group is normalised to the 7-А form")
    void normalize_whenValid_returnsCanonicalForm(String input, String expected) {
        assertThat(ClassGroups.normalize(input)).isEqualTo(expected);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"13-А", "0-А", "7-АБ", "7", "А", "7-1", "7-Z"})
    @DisplayName("TC-03, BR-05: invalid class group returns null")
    void normalize_whenInvalid_returnsNull(String input) {
        assertThat(ClassGroups.normalize(input)).isNull();
    }
}
