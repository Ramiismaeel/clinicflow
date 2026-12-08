package com.clinicflow.tenant;

import static java.lang.annotation.ElementType.FIELD;
import static java.lang.annotation.ElementType.PARAMETER;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import java.lang.annotation.Documented;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import jakarta.validation.ReportAsSingleViolation;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Slug format and length from {@link SlugPolicy}, reported as one user-facing message.
 * No trimming or lowercasing: the client sends an already valid slug.
 */
@NotNull
@Size(min = SlugPolicy.MIN_LENGTH, max = SlugPolicy.MAX_LENGTH)
@Pattern(regexp = SlugPolicy.PATTERN)
@ReportAsSingleViolation
@Constraint(validatedBy = {})
@Documented
@Target({FIELD, PARAMETER})
@Retention(RUNTIME)
public @interface ValidSlug {

    String message() default "Use 3 to 50 lowercase letters, numbers and single hyphens.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
