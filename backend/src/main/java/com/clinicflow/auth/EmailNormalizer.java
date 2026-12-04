package com.clinicflow.auth;

import java.util.Locale;

/**
 * The one place emails are normalized: on register, on login (CF-14) and later for Google
 * sign-in. Emails are unique on this value.
 */
public final class EmailNormalizer {

    private EmailNormalizer() {
    }

    public static String normalize(String email) {
        // Locale.ROOT: with a Turkish default locale, "I".toLowerCase() would give a dotless ı.
        return email == null ? null : email.strip().toLowerCase(Locale.ROOT);
    }
}
