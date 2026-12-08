package com.clinicflow.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class ValidPasswordTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    record Form(@ValidPassword String password) {
    }

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    private static List<String> messages(String password) {
        return validator.validate(new Form(password)).stream().map(ConstraintViolation::getMessage).toList();
    }

    @Test
    void eightCharactersAreEnough() {
        assertThat(messages("12345678")).isEmpty();
    }

    @Test
    void sevenCharactersAreTooShort() {
        assertThat(messages("1234567")).containsExactly("Use at least 8 characters.");
    }

    @Test
    void seventyTwoAsciiCharactersAreAllowed() {
        assertThat(messages("a".repeat(72))).isEmpty();
    }

    @Test
    void seventyThreeBytesAreTooLong() {
        assertThat(messages("a".repeat(73))).containsExactly("This password is too long.");
    }

    @Test
    void multiByteCharactersCountAsBytes() {
        // 25 characters, but 75 bytes in UTF-8: BCrypt would throw.
        assertThat(messages("€".repeat(25))).containsExactly("This password is too long.");
    }
}
