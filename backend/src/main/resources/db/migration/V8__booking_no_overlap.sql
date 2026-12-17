-- CF-21: a staff member never has two confirmed bookings that overlap (ADR-002). The booking
-- service checks first for a friendly answer; this closes the race between two requests.
-- '[)' allows back-to-back bookings, and cancelled bookings do not count. staff_id is unique
-- across tenants, so tenant_id is not needed here. btree_gist (V1) provides "=" on uuid.

ALTER TABLE booking
    ADD CONSTRAINT ex_booking_staff_overlap EXCLUDE USING gist (
        staff_id WITH =,
        tstzrange(start_at, end_at, '[)') WITH &&
    ) WHERE (status = 'CONFIRMED');
