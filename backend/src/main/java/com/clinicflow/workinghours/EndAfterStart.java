package com.clinicflow.workinghours;

import static java.lang.annotation.ElementType.TYPE;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;

/**
 * A {@link TimeWindow}'s end is after its start. Reported on the {@code end} field (e.g.
 * {@code windows[2].end}), so the form can mark it. Missing times are left to {@code @NotNull}.
 */
@Constraint(validatedBy = EndAfterStart.Validator.class)
@Documented
@Target(TYPE)
@Retention(RUNTIME)
public @interface EndAfterStart {

    String message() default "End must be after start.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};

    class Validator implements ConstraintValidator<EndAfterStart, TimeWindow> {

        @Override
        public boolean isValid(TimeWindow window, ConstraintValidatorContext context) {
            if (window == null || window.start() == null || window.end() == null
                    || window.start().isBefore(window.end())) {
                return true;
            }
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("end")
                    .addConstraintViolation();
            return false;
        }
    }
}
