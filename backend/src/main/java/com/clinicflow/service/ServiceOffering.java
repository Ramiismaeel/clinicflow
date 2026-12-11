package com.clinicflow.service;

import java.time.Instant;
import java.util.UUID;

import com.clinicflow.tenant.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Something a customer can book, e.g. "Haircut, 45 min". Called {@code ServiceOffering} in code
 * only to avoid a clash with Spring's {@code @Service}; it is a "service" everywhere else (table,
 * API, UI). Never hard-deleted: deactivated instead (CF-34).
 */
@Entity
@Table(name = "service")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class ServiceOffering extends TenantScopedEntity {

    /** Unique index on {@code (tenant_id, lower(name))}, see V3 migration. */
    static final String NAME_CONSTRAINT = "uk_service_tenant_name";

    static final int NAME_MAX_LENGTH = 100;
    static final int DESCRIPTION_MAX_LENGTH = 500;
    /** Durations follow the 15-minute slot grid. */
    static final int DURATION_STEP_MINUTES = 15;
    static final int DURATION_MAX_MINUTES = 480;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    private String description;

    @Column(name = "duration_minutes", nullable = false)
    private int durationMinutes;

    /** In the smallest currency unit; {@code null} means no price is shown. */
    @Column(name = "price_cents")
    private Integer priceCents;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    ServiceOffering(String name, String description, int durationMinutes, Integer priceCents) {
        this.name = name;
        this.description = description;
        this.durationMinutes = durationMinutes;
        this.priceCents = priceCents;
        this.active = true;
        this.createdAt = Instant.now();
    }
}
