package com.clinicflow.support;

import java.util.UUID;

/**
 * Unique values per test, so tests never depend on each other's rows and need no cleanup
 * (rows accumulate in clinicflow_test; that is fine). Assert with {@code existsBy...}, never
 * with {@code count()}.
 */
public final class TestData {

    public static final String PASSWORD = "correct-horse-42";

    private TestData() {
    }

    /** "t-" + UUID = 38 characters, valid against the slug rules (max 50). */
    public static String uniqueSlug() {
        return "t-" + UUID.randomUUID();
    }

    public static String uniqueEmail() {
        return "owner-" + UUID.randomUUID() + "@example.com";
    }

    /** JSON body for {@code POST /api/auth/register}; {@code null} values are sent as JSON null. */
    public static String registerJson(String businessName, String slug, String timezone,
                                      String email, String password) {
        return """
                {"businessName": %s, "slug": %s, "timezone": %s, "email": %s, "password": %s}
                """.formatted(json(businessName), json(slug), json(timezone), json(email), json(password));
    }

    public static String registerJson(String slug, String email) {
        return registerJson("Bloom Salon", slug, "Europe/Berlin", email, PASSWORD);
    }

    /** JSON body for {@code POST /api/auth/login}; {@code null} values are sent as JSON null. */
    public static String loginJson(String email, String password) {
        return """
                {"email": %s, "password": %s}
                """.formatted(json(email), json(password));
    }

    private static String json(String value) {
        return value == null ? "null"
                : '"' + value.replace("\\", "\\\\").replace("\"", "\\\"") + '"';
    }
}
