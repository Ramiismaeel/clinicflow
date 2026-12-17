package com.clinicflow.booking;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/** Every query is scoped to the current tenant by the tenant filter (ADR-001), {@code findById} included. */
public interface BookingRepository extends JpaRepository<Booking, UUID> {

    /** Joins the names in, so a page of bookings costs one query instead of three more per row. */
    String SELECT_DETAILS = """
            select new com.clinicflow.booking.BookingDetails(
                b.id, b.startAt, b.endAt, b.status, s.name, m.name, c.name, c.email, c.phone)
            from Booking b
              join ServiceOffering s on s.id = b.serviceId
              join StaffMember m on m.id = b.staffId
              join Customer c on c.id = b.customerId
            """;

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

    /**
     * Bookings starting in {@code [start, end)}, earliest first; the id keeps the order stable
     * across pages when two staff members have bookings at the same time.
     *
     * @param status  {@code null} means any
     * @param staffId {@code null} means any
     */
    @Query(SELECT_DETAILS + """
            where b.startAt >= :start
              and b.startAt < :end
              and (:status is null or b.status = :status)
              and (:staffId is null or b.staffId = :staffId)
            order by b.startAt, b.id""")
    Page<BookingDetails> findDetails(Instant start, Instant end, BookingStatus status, UUID staffId,
                                     Pageable pageable);

    @Query(SELECT_DETAILS + "where b.id = :id")
    Optional<BookingDetails> findDetailsById(UUID id);
}
