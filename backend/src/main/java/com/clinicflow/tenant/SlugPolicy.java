package com.clinicflow.tenant;

import java.util.Set;

/**
 * Rules for the public booking page slug ({@code /b/{slug}}).
 * Format and length are checked by {@link ValidSlug} (400); reserved and taken slugs are
 * both "not available" (409), without saying which.
 */
public final class SlugPolicy {

    public static final String PATTERN = "^[a-z0-9]+(-[a-z0-9]+)*$";
    public static final int MIN_LENGTH = 3;
    public static final int MAX_LENGTH = 50;

    /** Words that clash with app routes. "b" is also too short, but stays listed for clarity. */
    private static final Set<String> RESERVED = Set.of("app", "api", "admin", "login", "b");

    private SlugPolicy() {
    }

    public static boolean isReserved(String slug) {
        return RESERVED.contains(slug);
    }
}
