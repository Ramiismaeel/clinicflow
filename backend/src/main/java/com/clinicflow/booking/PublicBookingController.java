package com.clinicflow.booking;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/**
 * Public, no login. {@code TenantContextFilter} turns the slug into the current tenant (or a 404)
 * before the request gets here, so the methods don't read it.
 */
@RestController
@RequestMapping("/api/public/{slug}/bookings")
@RequiredArgsConstructor
public class PublicBookingController {

    private final BookingService bookingService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingConfirmation create(@Valid @RequestBody CreateBookingRequest request) {
        return bookingService.create(request);
    }
}
