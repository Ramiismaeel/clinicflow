package com.clinicflow.staff;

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
 * A person customers can book. Names need not be unique; the title tells two "Anna"s apart.
 * Never hard-deleted: deactivated instead (CF-34). Assigned services live in {@link StaffServiceLink}.
 */
@Entity
@Table(name = "staff_member")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class StaffMember extends TenantScopedEntity {

    static final int NAME_MAX_LENGTH = 100;
    static final int TITLE_MAX_LENGTH = 100;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String name;

    /** E.g. "Senior stylist"; optional. */
    private String title;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    StaffMember(String name, String title) {
        this.name = name;
        this.title = title;
        this.active = true;
        this.createdAt = Instant.now();
    }
}
