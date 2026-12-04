package com.clinicflow.common.persistence;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;

/**
 * Helps services turn a known database constraint violation (e.g. a unique slug lost in a race)
 * into a domain error, while every other violation still surfaces as a 500.
 * <p>
 * Hibernate 7.4 reads the constraint name from Postgres' English error text
 * ({@code ... constraint "uk_tenant_slug"}), so the server's {@code lc_messages} must be English.
 * The race tests in {@code RegistrationFailureIntegrationTest} fail if that ever changes.
 */
public final class ConstraintViolations {

    private ConstraintViolations() {
    }

    /** True if {@code ex} was caused by the database constraint or unique index {@code constraintName}. */
    public static boolean isViolationOf(DataIntegrityViolationException ex, String constraintName) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation) {
                return constraintName.equalsIgnoreCase(violation.getConstraintName());
            }
        }
        return false;
    }
}
