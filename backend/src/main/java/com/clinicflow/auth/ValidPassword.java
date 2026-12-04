package com.clinicflow.auth;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.nio.charset.StandardCharsets;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/**
 * At least 8 characters and at most 72 bytes in UTF-8. BCrypt only uses 72 bytes, and Spring
 * Security's BCrypt throws for longer input, so without the byte check a long non-ASCII
 * password would cause a 500. {@code null} is valid; combine with {@code @NotNull}.
 */
@Constraint(validatedBy = ValidPassword.Validator.class)
@Documented
@Target({FIELD, PARAMETER})
@Retention(RUNTIME)
public @interface ValidPassword {

    int MIN_LENGTH = 8;
    int MAX_BYTES = 72;

    String message() default "Use at least 8 characters.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<ValidPassword, String> {

        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            if (value == null) {
                return true;
            }
            if (value.codePointCount(0, value.length()) < MIN_LENGTH) {
                return false;
            }
            if (value.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
                context.disableDefaultConstraintViolation();
                context.buildConstraintViolationWithTemplate("This password is too long.")
                        .addConstraintViolation();
                return false;
            }
            return true;
        }
    }
}
