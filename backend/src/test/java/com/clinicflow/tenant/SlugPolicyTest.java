package com.clinicflow.tenant;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

/** Format and length boundaries without a database (fixed values would clash across runs there). */
class SlugPolicyTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private static boolean isValidFormat(String slug) {
        return validator.validate(new SlugController.SlugQuery(slug)).isEmpty();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "abc",                                                  // 3 = minimum
            "bloom-salon",
            "salon-24",
            "a1-b2-c3",
            "abcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuvwx",   // 50 = maximum
    })
    void acceptsValidSlugs(String slug) {
        assertThat(isValidFormat(slug)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            "ab",                                                   // too short
            "abcdefghijklmnopqrstuvwxyzabcdefghijklmnopqrstuvwxy",  // 51, too long
            "Bloom-salon",                                          // uppercase
            "bloom salon",
            "bloom_salon",
            "-bloom",
            "bloom-",
            "bloom--salon",
            " bloom",                                               // not trimmed
            "bloom ",
            "café",
    })
    void rejectsInvalidSlugs(String slug) {
        assertThat(isValidFormat(slug)).isFalse();
    }

    @Test
    void rejectsNull() {
        assertThat(isValidFormat(null)).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"app", "api", "admin", "login", "b"})
    void reservedWords(String slug) {
        assertThat(SlugPolicy.isReserved(slug)).isTrue();
    }

    @ParameterizedTest
    @ValueSource(strings = {"bloom-salon", "apps", "my-admin"})
    void ordinarySlugsAreNotReserved(String slug) {
        assertThat(SlugPolicy.isReserved(slug)).isFalse();
    }
}
