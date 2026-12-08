package com.clinicflow.staff;

import java.io.Serializable;
import java.util.UUID;

import org.springframework.data.domain.Persistable;

import com.clinicflow.tenant.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * One row of {@code staff_service}: staff member X offers service Y. An entity (not a
 * {@code @ManyToMany}) so that it extends {@link TenantScopedEntity}: {@code tenant_id} is set on
 * insert, and the composite foreign keys then reject any link to another tenant's staff or service.
 * <p>
 * {@link Persistable} with an "is new" flag, because the id is assigned, not generated: without it
 * Spring Data would run a SELECT before every insert.
 */
@Entity
@Table(name = "staff_service")
@IdClass(StaffServiceLink.Key.class)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StaffServiceLink extends TenantScopedEntity implements Persistable<StaffServiceLink.Key> {

    /** Composite primary key {@code (staff_id, service_id)}. */
    @Getter
    @EqualsAndHashCode
    @NoArgsConstructor(access = AccessLevel.PROTECTED)
    @AllArgsConstructor
    public static class Key implements Serializable {
        private UUID staffId;
        private UUID serviceId;
    }

    @Id
    @Column(name = "staff_id")
    private UUID staffId;

    @Id
    @Column(name = "service_id")
    private UUID serviceId;

    @Transient
    @Getter(AccessLevel.NONE)
    private boolean newEntity;

    StaffServiceLink(UUID staffId, UUID serviceId) {
        this.staffId = staffId;
        this.serviceId = serviceId;
        this.newEntity = true;
    }

    @Override
    public Key getId() {
        return new Key(staffId, serviceId);
    }

    @Override
    public boolean isNew() {
        return newEntity;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        newEntity = false;
    }
}
