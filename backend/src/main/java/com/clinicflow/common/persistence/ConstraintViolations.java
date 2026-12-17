package com.clinicflow.common.persistence;

import java.sql.SQLException;

import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataAccessException;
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

    /** PostgreSQL {@code exclusion_violation}. */
    private static final String EXCLUSION_VIOLATION = "23P01";
    /** PostgreSQL {@code deadlock_detected}. */
    private static final String DEADLOCK = "40P01";

    private ConstraintViolations() {
    }

    /**
     * True if an insert lost against a conflicting row under an {@code EXCLUDE} constraint, e.g.
     * overlapping bookings (ADR-002).
     * <p>
     * That includes a deadlock: PostgreSQL inserts the row first and checks the constraint after, so
     * two simultaneous inserts can each wait for the other, and one is then aborted. Only call this
     * for a statement where the exclusion constraint is the only possible cause of a deadlock.
     */
    public static boolean isLostExclusionRace(DataAccessException ex) {
        for (Throwable cause = ex; cause != null; cause = cause.getCause()) {
            if (cause instanceof SQLException sql) {
                return EXCLUSION_VIOLATION.equals(sql.getSQLState()) || DEADLOCK.equals(sql.getSQLState());
            }
        }
        return false;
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
