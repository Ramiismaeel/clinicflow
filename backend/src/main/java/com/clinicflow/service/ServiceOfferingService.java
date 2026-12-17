package com.clinicflow.service;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clinicflow.common.error.ConflictException;
import com.clinicflow.common.error.NotFoundException;
import com.clinicflow.common.persistence.ConstraintViolations;

import lombok.RequiredArgsConstructor;

/**
 * The current tenant's services. No method takes a tenant id: the tenant filter scopes every
 * read, and {@code TenantScopedEntity} sets {@code tenant_id} on insert.
 */
@Service
@RequiredArgsConstructor
public class ServiceOfferingService {

    /** Also for another tenant's id: 404, not 403, so ids of other businesses don't leak (ADR-006). */
    public static final String NOT_FOUND = "Service not found.";
    static final String NAME_TAKEN = "A service with this name already exists.";

    private static final Sort BY_NAME = Sort.by(Sort.Order.asc("name").ignoreCase());

    private final ServiceOfferingRepository repository;

    /** Active and inactive services, sorted by name (case-insensitive). */
    @Transactional(readOnly = true)
    public List<ServiceOffering> list() {
        return repository.findAll(BY_NAME);
    }

    /** The services customers can book, sorted by name (case-insensitive). */
    @Transactional(readOnly = true)
    public List<ServiceOffering> listActive() {
        return repository.findByActiveTrue(BY_NAME);
    }

    /** @throws NotFoundException if the id is unknown or belongs to another tenant */
    @Transactional(readOnly = true)
    public ServiceOffering get(UUID id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    /**
     * For public booking, where an inactive service does not exist.
     *
     * @throws NotFoundException if the id is unknown, inactive or belongs to another tenant
     */
    @Transactional(readOnly = true)
    public ServiceOffering getActive(UUID id) {
        return repository.findByIdAndActiveTrue(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    /**
     * For other features that reference services (e.g. staff assignments).
     *
     * @throws NotFoundException unless every id is a service of the current tenant; does not say
     *                           which id failed or whether it belongs to another tenant
     */
    @Transactional(readOnly = true)
    public void requireAllExist(Set<UUID> ids) {
        if (!ids.isEmpty() && repository.countByIdIn(ids) != ids.size()) {
            throw new NotFoundException(NOT_FOUND);
        }
    }

    /** @throws ConflictException if this business already has a service with that name (any case) */
    @Transactional
    public ServiceOffering create(CreateServiceRequest request) {
        // Checked first for a clean 409; the unique index below still catches a concurrent insert.
        if (repository.existsByNameIgnoreCase(request.name())) {
            throw new ConflictException(NAME_TAKEN);
        }
        ServiceOffering service = new ServiceOffering(
                request.name(), request.description(), request.durationMinutes(), request.priceCents());
        try {
            // Flush now so a unique violation is thrown here, not at commit.
            return repository.saveAndFlush(service);
        } catch (DataIntegrityViolationException ex) {
            if (ConstraintViolations.isViolationOf(ex, ServiceOffering.NAME_CONSTRAINT)) {
                throw new ConflictException(NAME_TAKEN);
            }
            throw ex;
        }
    }
}
