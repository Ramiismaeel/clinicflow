package com.clinicflow.tenant;

import java.util.UUID;

/** The tenant fields the owner's frontend needs, used by register and {@code /api/me}. */
public record TenantSummary(UUID id, String name, String slug, String timezone) {

    public static TenantSummary of(Tenant tenant) {
        return new TenantSummary(tenant.getId(), tenant.getName(), tenant.getSlug(), tenant.getTimezone());
    }
}
