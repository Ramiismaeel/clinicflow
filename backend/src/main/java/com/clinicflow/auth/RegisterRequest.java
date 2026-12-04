package com.clinicflow.auth;

import com.clinicflow.tenant.ValidSlug;
import com.clinicflow.tenant.ValidTimeZone;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/auth/register}. Has no role field on purpose: the owner role is
 * set by the server, and unknown JSON properties such as {@code role} are ignored.
 */
public record RegisterRequest(
        @NotBlank @Size(max = 100) String businessName,
        @ValidSlug String slug,
        @NotBlank @ValidTimeZone String timezone,
        @NotBlank @Email @Size(max = 254) String email,
        @NotNull @ValidPassword String password) {

    /** Runs before validation, so {@code " Bob@Example.com "} is checked as {@code bob@example.com}. */
    public RegisterRequest {
        businessName = businessName == null ? null : businessName.strip();
        email = EmailNormalizer.normalize(email);
    }

    /** Keeps the password out of logs and error messages. */
    @Override
    public String toString() {
        return "RegisterRequest[businessName=%s, slug=%s, timezone=%s, email=%s]"
                .formatted(businessName, slug, timezone, email);
    }
}
