package com.clinicflow.customer;

import java.time.Instant;
import java.util.UUID;

import com.clinicflow.tenant.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * A guest who booked at this business: no login, unique by normalized email within the tenant.
 * Read-only in Java: rows are created only by {@link CustomerRepository#insertIfAbsent}, hence no
 * public constructor and no generated id.
 */
@Entity
@Table(name = "customer")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Customer extends TenantScopedEntity {

    @Id
    private UUID id;

    @Column(nullable = false)
    private String name;

    /** Normalized: trimmed and lowercase. */
    @Column(nullable = false)
    private String email;

    private String phone;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
}
