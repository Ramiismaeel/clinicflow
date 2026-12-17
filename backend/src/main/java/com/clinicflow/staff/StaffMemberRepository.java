package com.clinicflow.staff;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

/** Every query is scoped to the current tenant by the tenant filter (ADR-001), {@code findById} included. */
public interface StaffMemberRepository extends JpaRepository<StaffMember, UUID> {

    Optional<StaffMember> findByIdAndActiveTrue(UUID id);

    /** Sorted by name (case-insensitive); the id keeps the order stable for equal names. */
    @Query("""
            select s from StaffMember s
            where s.active = true
              and exists (select 1 from StaffServiceLink l where l.staffId = s.id and l.serviceId = :serviceId)
            order by lower(s.name), s.id""")
    List<StaffMember> findActiveOffering(UUID serviceId);

    /** {@code SELECT ... FOR UPDATE}: the row stays locked until the transaction ends. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<StaffMember> findForUpdateById(UUID id);
}
