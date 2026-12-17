package com.clinicflow.booking;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Every query is scoped to the current tenant by the tenant filter (ADR-001), {@code findById} included. */
public interface BookingRepository extends JpaRepository<Booking, UUID> {

    /** Half-open like {@link BusyInterval}: back-to-back bookings do not overlap. */
    @Query("""
            select count(b) > 0 from Booking b
            where b.staffId = :staffId
              and b.status = com.clinicflow.booking.BookingStatus.CONFIRMED
              and b.startAt < :end
              and b.endAt > :start""")
    boolean existsConfirmedOverlap(UUID staffId, Instant start, Instant end);

    /** The bookings {@link #existsConfirmedOverlap} looks for, in no particular order. */
    @Query("""
            select b from Booking b
            where b.staffId = :staffId
              and b.status = com.clinicflow.booking.BookingStatus.CONFIRMED
              and b.startAt < :end
              and b.endAt > :start""")
    List<Booking> findConfirmedOverlapping(UUID staffId, Instant start, Instant end);
}
