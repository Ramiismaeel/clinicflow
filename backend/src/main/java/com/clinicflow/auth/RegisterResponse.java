package com.clinicflow.auth;

import java.util.UUID;

import com.clinicflow.tenant.TenantSummary;

/**
 * 201 body of {@code POST /api/auth/register}. Includes an access token so the owner is logged in
 * right after sign-up. Never contains the password hash.
 */
public record RegisterResponse(TenantSummary tenant, OwnerSummary owner, String accessToken, long expiresIn) {

    public record OwnerSummary(UUID id, String email, Role role) {
    }

    static RegisterResponse of(RegistrationService.Registration registration, AccessToken token) {
        AppUser owner = registration.owner();
        return new RegisterResponse(
                TenantSummary.of(registration.tenant()),
                new OwnerSummary(owner.getId(), owner.getEmail(), owner.getRole()),
                token.accessToken(),
                token.expiresIn());
    }

    /** Keeps the token out of logs. */
    @Override
    public String toString() {
        return "RegisterResponse[tenant=%s, owner=%s, accessToken=***, expiresIn=%d]"
                .formatted(tenant, owner, expiresIn);
    }
}
