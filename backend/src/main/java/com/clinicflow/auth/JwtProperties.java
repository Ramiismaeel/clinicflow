package com.clinicflow.auth;

import java.time.Duration;
import java.util.Base64;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Access token settings. The secret comes from the {@code JWT_SECRET} env var (Base64, at least
 * 256 bits for HS256). The app refuses to start with a missing, malformed or short secret.
 *
 * @param secret         Base64-encoded HMAC key, never logged
 * @param accessTokenTtl lifetime of an access token, about 15 minutes (ADR-004)
 */
@ConfigurationProperties("clinicflow.jwt")
public record JwtProperties(String secret, Duration accessTokenTtl) {

    static final int MIN_SECRET_BYTES = 32;

    public JwtProperties {
        // Messages never include the secret itself.
        if (secret == null || secret.isBlank()) {
            throw new IllegalArgumentException("clinicflow.jwt.secret (env JWT_SECRET) must be set.");
        }
        if (decode(secret).length < MIN_SECRET_BYTES) {
            throw new IllegalArgumentException(
                    "clinicflow.jwt.secret (env JWT_SECRET) must be at least " + MIN_SECRET_BYTES
                            + " bytes (256 bits) after Base64 decoding.");
        }
        if (accessTokenTtl == null || !accessTokenTtl.isPositive()) {
            throw new IllegalArgumentException("clinicflow.jwt.access-token-ttl must be positive.");
        }
    }

    SecretKey signingKey() {
        return new SecretKeySpec(decode(secret), "HmacSHA256");
    }

    private static byte[] decode(String secret) {
        try {
            return Base64.getDecoder().decode(secret.strip());
        } catch (IllegalArgumentException ex) {
            // Not chained: the cause message could echo part of the input.
            throw new IllegalArgumentException("clinicflow.jwt.secret (env JWT_SECRET) must be Base64.");
        }
    }

    /** Keeps the secret out of logs, e.g. Boot's binding error reports. */
    @Override
    public String toString() {
        return "JwtProperties[secret=***, accessTokenTtl=%s]".formatted(accessTokenTtl);
    }
}
