package com.clinicflow.support;

import java.util.UUID;

/**
 * Test values. Tables are emptied before each test ({@code DatabaseCleaner}); slugs and emails
 * are still unique so that several owners in one test never collide.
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
