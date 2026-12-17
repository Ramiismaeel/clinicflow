package com.clinicflow.booking;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import com.clinicflow.tenant.TenantScopedEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * An appointment of one customer with one staff member, {@code [startAt, endAt)}. The end is stored,
 * not derived, so changing a service's duration later does not move existing bookings.
 */
@Entity
@Table(name = "booking")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Booking extends TenantScopedEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "staff_id", nullable = false, updatable = false)
    private UUID staffId;

    @Column(name = "service_id", nullable = false, updatable = false)
    private UUID serviceId;

    @Column(name = "customer_id", nullable = false, updatable = false)
    private UUID customerId;

    @Column(name = "start_at", nullable = false, updatable = false)
    private Instant startAt;

    @Column(name = "end_at", nullable = false, updatable = false)
    private Instant endAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BookingStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    /** A new, confirmed booking. */
    Booking(UUID staffId, UUID serviceId, UUID customerId, Instant startAt, Duration duration) {
        this.staffId = staffId;
        this.serviceId = serviceId;
        this.customerId = customerId;
        this.startAt = startAt;
        this.endAt = startAt.plus(duration);
        this.status = BookingStatus.CONFIRMED;
        this.createdAt = Instant.now();
    }
}
