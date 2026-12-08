package com.clinicflow.tenant;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Supplies the {@code tenantId} parameter of the auto-enabled tenant filter (see
 * {@link TenantScopedEntity}). Instantiated by Hibernate.
 * <p>
 * Without a tenant it returns the nil UUID, which no tenant has: queries then match no rows
 * instead of every row (fail closed).
 */
public class CurrentTenantIdResolver implements Supplier<UUID> {

    static final UUID NO_TENANT = new UUID(0L, 0L);

    @Override
    public UUID get() {
        return TenantContext.current().orElse(NO_TENANT);
    }
}
