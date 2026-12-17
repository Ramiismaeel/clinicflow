package com.clinicflow.booking;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clinicflow.common.error.InvalidRequestException;
import com.clinicflow.common.error.NotFoundException;
import com.clinicflow.tenant.TenantService;

import lombok.RequiredArgsConstructor;

/**
 * The owner's view of the current tenant's bookings. No method takes a tenant id: the tenant
 * filter scopes every read. Creating bookings is in {@link BookingService}.
 */
@Service
@RequiredArgsConstructor
public class BookingQueryService {

    static final String NOT_FOUND = "Booking not found.";
    static final String RANGE_REVERSED = "The end date must not be before the start date.";
    static final String RANGE_TOO_LONG = "Please choose a period of at most 62 days.";
    static final String DATE_OUT_OF_RANGE = "Please choose dates between the years 2000 and 2999.";
    static final String INVALID_PAGE = "The page must be between 0 and 1000000.";
    static final String INVALID_SIZE = "The page size must be between 1 and 100.";

    private static final int DEFAULT_RANGE_DAYS = 7;
    private static final int MAX_RANGE_DAYS = 62;
    private static final int MAX_SIZE = 100;
    /** Keeps {@code page * size} within an int, which the database driver needs. */
    private static final int MAX_PAGE = 1_000_000;

    private final BookingRepository bookingRepository;
    private final TenantService tenantService;
    private final Clock clock;

    /**
     * Bookings that start between {@code from} and {@code to}, both included, earliest first.
     *
     * @param from    a day in the tenant's timezone; {@code null} means today
     * @param to      a day in the tenant's timezone; {@code null} means 7 days after {@code from}
     * @param status  {@code null} means any
     * @param staffId {@code null} means any; an unknown id gives an empty page
     * @throws InvalidRequestException if the range is reversed, too long or too far away, or the
     *                                 page or size is out of bounds
     */
    @Transactional(readOnly = true)
    public Page<BookingResponse> list(LocalDate from, LocalDate to, BookingStatus status, UUID staffId,
                                      int page, int size) {
        require(page >= 0 && page <= MAX_PAGE, INVALID_PAGE);
        require(size >= 1 && size <= MAX_SIZE, INVALID_SIZE);

        ZoneId zone = tenantService.currentTimeZone();
        LocalDate first = from != null ? from : LocalDate.now(clock.withZone(zone));
        // Checked before any date arithmetic, which overflows at the far end of the supported years.
        require(isSupported(first), DATE_OUT_OF_RANGE);
        LocalDate last = to != null ? to : first.plusDays(DEFAULT_RANGE_DAYS);
        require(isSupported(last), DATE_OUT_OF_RANGE);
        require(!last.isBefore(first), RANGE_REVERSED);
        require(ChronoUnit.DAYS.between(first, last) <= MAX_RANGE_DAYS, RANGE_TOO_LONG);

        return bookingRepository.findDetails(
                        first.atStartOfDay(zone).toInstant(),
                        last.plusDays(1).atStartOfDay(zone).toInstant(),
                        status, staffId, PageRequest.of(page, size))
                .map(booking -> BookingResponse.of(booking, zone));
    }

    /** @throws NotFoundException if the booking is unknown or belongs to another tenant */
    @Transactional(readOnly = true)
    public BookingResponse get(UUID id) {
        return bookingRepository.findDetailsById(id)
                .map(booking -> BookingResponse.of(booking, tenantService.currentTimeZone()))
                .orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    private static boolean isSupported(LocalDate date) {
        return date.getYear() >= 2000 && date.getYear() <= 2999;
    }

    private static void require(boolean condition, String message) {
        if (!condition) {
            throw new InvalidRequestException(message);
        }
    }
}
