package com.clinicflow.tenant;

import java.time.ZoneId;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clinicflow.common.error.ConflictException;
import com.clinicflow.common.persistence.ConstraintViolations;

import lombok.RequiredArgsConstructor;

/**
 * Creates businesses. Kept apart from the password part of registration so that a future
 * "set up your business" step after Google sign-in can reuse it.
 */
@Service
@RequiredArgsConstructor
public class TenantService {

    public static final String SLUG_NOT_AVAILABLE = "This address is not available. Please choose another one.";

    private final TenantRepository tenantRepository;

    /** Reserved and taken slugs are both unavailable; callers are not told which. */
    @Transactional(readOnly = true)
    public boolean isSlugAvailable(String slug) {
        return !SlugPolicy.isReserved(slug) && !tenantRepository.existsBySlug(slug);
    }

    /** {@code tenant} is a global table, so this loads exactly the tenant from {@link TenantContext}. */
    @Transactional(readOnly = true)
    public Tenant current() {
        return tenantRepository.findById(TenantContext.require()).orElseThrow();
    }

    /** The current tenant's timezone, for converting between local times and instants (ADR-003). */
    @Transactional(readOnly = true)
    public ZoneId currentTimeZone() {
        return ZoneId.of(current().getTimezone());
    }

    /**
     * Joins the caller's transaction (REQUIRED), so a failure later in registration also
     * removes the tenant row. Never change this to REQUIRES_NEW.
     *
     * @throws ConflictException if the slug is reserved or taken, also when another request
     *                           took it between the check and the insert
     */
    @Transactional
    public Tenant create(String name, String slug, String timezone) {
        if (!isSlugAvailable(slug)) {
            throw new ConflictException(SLUG_NOT_AVAILABLE);
        }
        try {
            // Flush now so a unique violation is thrown here, not at commit.
            return tenantRepository.saveAndFlush(new Tenant(name, slug, timezone));
        } catch (DataIntegrityViolationException ex) {
            if (ConstraintViolations.isViolationOf(ex, Tenant.SLUG_CONSTRAINT)) {
                throw new ConflictException(SLUG_NOT_AVAILABLE);
            }
            throw ex;
        }
    }
}
