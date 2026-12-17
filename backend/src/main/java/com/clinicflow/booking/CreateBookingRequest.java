package com.clinicflow.booking;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.clinicflow.customer.CustomerDetails;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;

/**
 * Body of {@code POST /api/public/{slug}/bookings}. No tenant id (it comes from the slug), no end
 * time (start + service duration) and no status. Unknown JSON properties are ignored.
 *
 * @param startAt ISO-8601 with any offset; only the instant counts
 */
public record CreateBookingRequest(
        @NotNull UUID serviceId,
        @NotNull UUID staffId,
        @NotNull OffsetDateTime startAt,
        @NotNull @Valid CustomerDetails customer) {
}
