package com.clinicflow.tenant;

import java.util.UUID;

import org.hibernate.annotations.Filter;
import org.hibernate.annotations.FilterDef;
import org.hibernate.annotations.ParamDef;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import jakarta.persistence.PrePersist;
import lombok.Getter;

/**
 * Base class for every tenant table (ADR-001). The tenant filter is enabled in every Hibernate
 * session ({@code autoEnabled}) with the tenant from {@link TenantContext}, so no code path can
 * forget to turn it on.
 * <p>
 * What the filter covers (Hibernate 7.4, checked by {@code TenantIsolationIntegrationTest}):
 * <ul>
 *   <li>HQL/JPQL, Criteria and Spring Data derived queries.</li>
 *   <li>Load by id ({@code findById}, {@code EntityManager.find}), because of
 *       {@code applyToLoadByKey}.</li>
 * </ul>
 * What it does <b>not</b> cover: native SQL, {@code getReferenceById} /
 * {@code EntityManager.getReference} (an unloaded proxy), and bulk {@code update}/{@code delete}
 * queries. Scope those by {@code tenant_id} explicitly.
 * <p>
 * {@code tenant_id} is set from {@link TenantContext} on insert and can never change. Request DTOs
 * must not carry a tenant id.
 */
@MappedSuperclass
@FilterDef(
        name = TenantScopedEntity.TENANT_FILTER,
        defaultCondition = "tenant_id = :tenantId",
        parameters = @ParamDef(name = "tenantId", type = UUID.class, resolver = CurrentTenantIdResolver.class),
        autoEnabled = true,
        applyToLoadByKey = true)
@Filter(name = TenantScopedEntity.TENANT_FILTER)
@Getter
public abstract class TenantScopedEntity {

    public static final String TENANT_FILTER = "tenantFilter";

    @Column(name = "tenant_id", nullable = false, updatable = false)
    private UUID tenantId;

    /** @throws IllegalStateException if there is no tenant in the current context */
    @PrePersist
    void assignTenant() {
        tenantId = TenantContext.require();
    }
}
