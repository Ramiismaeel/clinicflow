package com.clinicflow.service;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

/** Every query is scoped to the current tenant by the tenant filter (ADR-001), {@code findById} included. */
public interface ServiceOfferingRepository extends JpaRepository<ServiceOffering, UUID> {

    boolean existsByNameIgnoreCase(String name);

    List<ServiceOffering> findByActiveTrue(Sort sort);

    Optional<ServiceOffering> findByIdAndActiveTrue(UUID id);

    long countByIdIn(Collection<UUID> ids);
}
