package com.clinicflow.auth;

import java.util.UUID;

import com.clinicflow.tenant.Tenant;

/** 201 body of {@code POST /api/auth/register}. Never contains the password hash. */
public record RegisterResponse(TenantSummary tenant, OwnerSummary owner) {

    public record TenantSummary(UUID id, String name, String slug, String timezone) {
    }

    public record OwnerSummary(UUID id, String email, Role role) {
    }

    static RegisterResponse of(Tenant tenant, AppUser owner) {
        return new RegisterResponse(
                new TenantSummary(tenant.getId(), tenant.getName(), tenant.getSlug(), tenant.getTimezone()),
                new OwnerSummary(owner.getId(), owner.getEmail(), owner.getRole()));
    }
}
