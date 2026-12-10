package com.clinicflow.workinghours;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import java.time.LocalTime;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/** A time on the 15-minute slot grid (:00, :15, :30, :45), without seconds. {@code null} is valid. */
@Constraint(validatedBy = QuarterHour.Validator.class)
@Documented
@Target({FIELD, PARAMETER})
@Retention(RUNTIME)
public @interface QuarterHour {

    String message() default "Use a time on the quarter hour, e.g. 09:15.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<QuarterHour, LocalTime> {

        @Override
        public boolean isValid(LocalTime time, ConstraintValidatorContext context) {
            return time == null || (time.getMinute() % 15 == 0 && time.getSecond() == 0 && time.getNano() == 0);
        }
    }
}
