package com.clinicflow.customer;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

/** Scoped by the tenant filter, except {@link #insertIfAbsent}, which takes the tenant id explicitly. */
public interface CustomerRepository extends JpaRepository<Customer, UUID> {

    Optional<Customer> findByEmail(String email);

    /**
     * Inserts the customer unless this tenant already has one with that email; an existing row is
     * not changed. If another transaction is inserting the same email right now, this waits for it
     * instead of failing. A plain insert would hit the unique key there, and PostgreSQL then
     * aborts the whole transaction.
     * <p>
     * Native SQL: neither the tenant filter nor {@code @PrePersist} applies, so the tenant id must
     * come from {@code TenantContext}.
     */
    @Modifying
    @Query(nativeQuery = true, value = """
            insert into customer (id, tenant_id, name, email, phone)
            values (:id, :tenantId, :name, :email, :phone)
            on conflict (tenant_id, email) do nothing""")
    void insertIfAbsent(UUID id, UUID tenantId, String name, String email, String phone);
}
