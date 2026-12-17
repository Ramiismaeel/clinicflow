package com.clinicflow.booking;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.UUID;

/**
 * A booking as its owner sees it; same shape for list and detail. Contains the customer's contact
 * data, so never return it from a public endpoint.
 *
 * @param startAt       with the business's offset at that time
 * @param endAt         with the business's offset at that time
 * @param customerPhone {@code null} if the customer gave none
 */
public record BookingResponse(
        UUID id,
        OffsetDateTime startAt,
        OffsetDateTime endAt,
        BookingStatus status,
        String serviceName,
        String staffName,
        String customerName,
        String customerEmail,
        String customerPhone) {

    static BookingResponse of(BookingDetails booking, ZoneId zone) {
        return new BookingResponse(booking.id(),
                booking.startAt().atZone(zone).toOffsetDateTime(),
                booking.endAt().atZone(zone).toOffsetDateTime(),
                booking.status(), booking.serviceName(), booking.staffName(),
                booking.customerName(), booking.customerEmail(), booking.customerPhone());
    }
}
