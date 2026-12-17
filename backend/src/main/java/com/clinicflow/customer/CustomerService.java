package com.clinicflow.customer;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.clinicflow.tenant.TenantContext;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository repository;

    /**
     * The current tenant's customer with this email, created if there is none. A returning
     * customer keeps the stored name and phone: the caller is anonymous and has not proved that
     * the email is theirs, so they must not be able to change the business's records.
     * <p>
     * Returns only the id, for the same reason: stored details must never reach a public response.
     * Runs in the caller's transaction, so a failed booking leaves no customer behind.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public UUID findOrCreate(CustomerDetails details) {
        repository.insertIfAbsent(UUID.randomUUID(), TenantContext.require(),
                details.name(), details.email(), details.phone());
        return repository.findByEmail(details.email()).orElseThrow().getId();
    }
}
