package com.clinicflow.booking;

import java.time.Instant;
import java.util.Objects;

/** Time a staff member is already booked: half-open {@code [start, end)}, like the database range. */
record BusyInterval(Instant start, Instant end) {

    BusyInterval {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("start must be before end");
        }
    }

    /** Half-open overlap: touching intervals ({@code end == other start}) do not overlap. */
    boolean overlaps(Instant otherStart, Instant otherEnd) {
        return start.isBefore(otherEnd) && otherStart.isBefore(end);
    }
}
