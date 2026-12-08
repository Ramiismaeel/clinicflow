package com.clinicflow.staff;

import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/** Every query is scoped to the current tenant by the tenant filter (ADR-001), {@code findById} included. */
public interface StaffMemberRepository extends JpaRepository<StaffMember, UUID> {
}
