package com.clinicflow.booking;

import java.time.Instant;
import java.util.UUID;

/** One booking with the names the owner sees, read in a single query (see {@link BookingRepository}). */
record BookingDetails(
        UUID id,
        Instant startAt,
        Instant endAt,
        BookingStatus status,
        String serviceName,
        String staffName,
        String customerName,
        String customerEmail,
        String customerPhone) {
}
