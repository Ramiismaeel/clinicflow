package com.clinicflow.tenant;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.time.ZoneId;
import java.util.Set;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/**
 * An IANA region id such as {@code Europe/Berlin}. Offsets like {@code +02:00} or
 * {@code UTC+2} are rejected even though {@link ZoneId#of} accepts them. {@code null} is valid;
 * combine with {@code @NotBlank}.
 */
@Constraint(validatedBy = ValidTimeZone.Validator.class)
@Documented
@Target({FIELD, PARAMETER})
@Retention(RUNTIME)
public @interface ValidTimeZone {

    String message() default "Choose a valid time zone.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<ValidTimeZone, String> {

        private static final Set<String> ZONE_IDS = ZoneId.getAvailableZoneIds();

        @Override
        public boolean isValid(String value, ConstraintValidatorContext context) {
            return value == null || ZONE_IDS.contains(value);
        }
    }
}
