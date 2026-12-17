package com.clinicflow.booking;

import java.time.OffsetDateTime;
import java.time.ZoneId;

/**
 * The public answer to a new booking. Anyone can call that endpoint, so this holds only what the
 * caller sent or can see on the booking page.
 *
 * @param startAt      with the business's offset at that time
 * @param endAt        with the business's offset at that time
 * @param timezone     the business's IANA zone id
 * @param customerName as entered in this request, never the name stored for a returning email
 */
public record BookingConfirmation(
        String serviceName,
        String staffName,
        OffsetDateTime startAt,
        OffsetDateTime endAt,
        String timezone,
        String customerName) {

    static BookingConfirmation of(Booking booking, String serviceName, String staffName, ZoneId zone,
                                  String customerName) {
        return new BookingConfirmation(serviceName, staffName,
                booking.getStartAt().atZone(zone).toOffsetDateTime(),
                booking.getEndAt().atZone(zone).toOffsetDateTime(),
                zone.getId(), customerName);
    }
}
