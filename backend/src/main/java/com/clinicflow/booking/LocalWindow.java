package com.clinicflow.booking;

import java.time.LocalTime;
import java.util.Objects;

/** A working window on one day, as local wall-clock times in the tenant's timezone: {@code [start, end)}. */
record LocalWindow(LocalTime start, LocalTime end) {

    LocalWindow {
        Objects.requireNonNull(start, "start");
        Objects.requireNonNull(end, "end");
        if (!start.isBefore(end)) {
            throw new IllegalArgumentException("start must be before end");
        }
    }
}
