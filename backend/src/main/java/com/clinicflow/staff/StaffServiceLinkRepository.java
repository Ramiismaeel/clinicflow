package com.clinicflow.staff;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Scoped by the tenant filter. Deletes go through loaded entities ({@code deleteAll(entities)}),
 * never bulk {@code delete} queries, which the filter does not cover.
 */
public interface StaffServiceLinkRepository extends JpaRepository<StaffServiceLink, StaffServiceLink.Key> {

    List<StaffServiceLink> findByStaffId(UUID staffId);

    boolean existsByStaffIdAndServiceId(UUID staffId, UUID serviceId);
}
