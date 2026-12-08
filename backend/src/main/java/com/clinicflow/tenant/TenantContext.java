package com.clinicflow.tenant;

import java.util.Optional;
import java.util.UUID;

/**
 * The tenant of the current request (ADR-001). Set only by {@link TenantContextFilter}: from the
 * access token's {@code tenant_id} claim, or from the slug on {@code /api/public/{slug}/**}.
 * Never from a header, query parameter or request body. The filter clears it when the request
 * ends, so a pooled thread never carries a tenant into the next request.
 * <p>
 * Without a tenant, tenant tables return no rows and inserts fail (fail closed).
 */
public final class TenantContext {

    private static final ThreadLocal<UUID> CURRENT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static Optional<UUID> current() {
        return Optional.ofNullable(CURRENT.get());
    }

    /** @throws IllegalStateException if no tenant is set: a bug, never a client error */
    public static UUID require() {
        UUID tenantId = CURRENT.get();
        if (tenantId == null) {
            throw new IllegalStateException("No tenant in the current context");
        }
        return tenantId;
    }

    static void set(UUID tenantId) {
        CURRENT.set(tenantId);
    }

    static void clear() {
        CURRENT.remove();
    }
}
