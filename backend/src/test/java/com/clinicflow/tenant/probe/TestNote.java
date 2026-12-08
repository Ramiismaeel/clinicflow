package com.clinicflow.tenant.probe;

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

/** Test-only tenant entity (table from {@code db/testmigration}), used to prove tenant isolation. */
@Entity
@Table(name = "test_note")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class TestNote extends TenantScopedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String text;

    public TestNote(String text) {
        this.text = text;
    }
}
