package com.clinicflow.booking;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.format.annotation.DateTimeFormat.ISO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

/** Public, no login; {@code TenantContextFilter} turns the slug into the current tenant. */
@RestController
@RequestMapping("/api/public/{slug}/availability")
@RequiredArgsConstructor
public class PublicAvailabilityController {

    private final BookingService bookingService;

    /** Start times with the business's offset, ascending. Says nothing about why a time is missing. */
    public record Availability(List<OffsetDateTime> slots) {
    }

    /** @param date the day in the business's timezone */
    @GetMapping
    public Availability get(@RequestParam UUID serviceId, @RequestParam UUID staffId,
                            @RequestParam @DateTimeFormat(iso = ISO.DATE) LocalDate date) {
        return new Availability(bookingService.freeSlots(serviceId, staffId, date));
    }
}
