package com.clinicflow.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

/** The app must refuse to start with a weak or missing JWT secret. */
class JwtPropertiesTest {

    private static final Duration TTL = Duration.ofMinutes(15);

    private static String base64OfLength(int bytes) {
        return Base64.getEncoder().encodeToString("x".repeat(bytes).getBytes(StandardCharsets.US_ASCII));
    }

    @Test
    void acceptsA256BitSecret() {
        JwtProperties properties = new JwtProperties(base64OfLength(32), TTL);

        assertThat(properties.signingKey().getEncoded()).hasSize(32);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejectsMissingSecret(String secret) {
        assertThatIllegalArgumentException().isThrownBy(() -> new JwtProperties(secret, TTL))
                .withMessageContaining("must be set");
    }

    @Test
    void rejectsSecretShorterThan256Bits() {
        assertThatIllegalArgumentException().isThrownBy(() -> new JwtProperties(base64OfLength(31), TTL))
                .withMessageContaining("at least 32 bytes");
    }

    @Test
    void rejectsNonBase64SecretWithoutEchoingIt() {
        String secret = "not base64 but long enough to be a secret!!";

        assertThatIllegalArgumentException().isThrownBy(() -> new JwtProperties(secret, TTL))
                .withMessageContaining("must be Base64")
                .withMessageNotContaining(secret)
                .withNoCause();
    }

    @Test
    void rejectsNonPositiveTtl() {
        assertThatIllegalArgumentException().isThrownBy(() -> new JwtProperties(base64OfLength(32), Duration.ZERO));
    }

    @Test
    void toStringHidesTheSecret() {
        String secret = base64OfLength(32);

        assertThat(new JwtProperties(secret, TTL).toString()).doesNotContain(secret);
    }
}
