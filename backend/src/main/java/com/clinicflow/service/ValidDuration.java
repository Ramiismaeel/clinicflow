package com.clinicflow.service;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/** Service duration in minutes: required, 15 to 480, on the 15-minute slot grid. One message for every case. */
@Constraint(validatedBy = ValidDuration.Validator.class)
@Documented
@Target({FIELD, PARAMETER})
@Retention(RUNTIME)
public @interface ValidDuration {

    String message() default "Use 15 to 480 minutes, in steps of 15.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<ValidDuration, Integer> {

        @Override
        public boolean isValid(Integer minutes, ConstraintValidatorContext context) {
            return minutes != null
                    && minutes > 0
                    && minutes <= ServiceOffering.DURATION_MAX_MINUTES
                    && minutes % ServiceOffering.DURATION_STEP_MINUTES == 0;
        }
    }
}
