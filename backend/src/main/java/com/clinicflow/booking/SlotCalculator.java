package com.clinicflow.booking;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.zone.ZoneOffsetTransition;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Computes the bookable start times for one staff member on one date. Pure Java: no Spring, no
 * database. This is the one place where local working hours become instants (ADR-003).
 *
 * <p>Rules:
 * <ul>
 *   <li>Slots start on the {@link SlotRules#grid() grid}, counted from each window's start
 *       (working hours are on the quarter hour), and the whole service must fit in the window.</li>
 *   <li>A slot is dropped if it overlaps a {@link BusyInterval} (half-open, touching is fine).</li>
 *   <li>A slot must start between {@code now + minNotice} and {@code now + horizon}, both
 *       inclusive.</li>
 * </ul>
 *
 * <p>Timezones and daylight saving time:
 * <ul>
 *   <li>The service duration is real elapsed time, and slots step on the instant timeline. A
 *       window that spans a DST change is therefore an hour shorter or longer in real time.</li>
 *   <li>A window covers the real time from the first moment the clock shows its start to the
 *       last moment the clock shows its end. A boundary that falls in a spring-forward gap moves
 *       to the transition (02:30 becomes 03:00 in Europe/Paris). A boundary that occurs twice on
 *       a fall-back night uses the earlier occurrence for the start and the later one for the
 *       end.</li>
 * </ul>
 */
final class SlotCalculator {

    private final Clock clock;
    private final SlotRules rules;

    SlotCalculator(Clock clock, SlotRules rules) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.rules = Objects.requireNonNull(rules, "rules");
    }

    /**
     * @param date            the day in the tenant's timezone
     * @param zone            the tenant's timezone
     * @param windows         the staff member's working windows for that day's weekday
     * @param serviceDuration how long the service takes; must be positive
     * @param busy            existing bookings of the staff member, in any order
     * @return slot start times, sorted ascending
     */
    List<Instant> slots(LocalDate date, ZoneId zone, List<LocalWindow> windows, Duration serviceDuration,
                        List<BusyInterval> busy) {
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(zone, "zone");
        Objects.requireNonNull(windows, "windows");
        Objects.requireNonNull(serviceDuration, "serviceDuration");
        Objects.requireNonNull(busy, "busy");
        if (!serviceDuration.isPositive()) {
            throw new IllegalArgumentException("serviceDuration must be positive");
        }

        Instant now = clock.instant();
        Instant earliest = now.plus(rules.minNotice());
        Instant latest = now.plus(rules.horizon());

        List<Instant> slots = new ArrayList<>();
        for (LocalWindow window : windows) {
            Instant windowStart = toInstant(date, window.start(), zone, false);
            Instant windowEnd = toInstant(date, window.end(), zone, true);
            for (Instant start = windowStart;
                 !start.plus(serviceDuration).isAfter(windowEnd) && !start.isAfter(latest);
                 start = start.plus(rules.grid())) {
                Instant end = start.plus(serviceDuration);
                if (!start.isBefore(earliest) && isFree(start, end, busy)) {
                    slots.add(start);
                }
            }
        }
        slots.sort(null);
        return List.copyOf(slots);
    }

    /** The notice and horizon rule alone; safe for any instant, however far away. */
    boolean isWithinBookingPeriod(Instant start) {
        Instant now = clock.instant();
        return !start.isBefore(now.plus(rules.minNotice())) && !start.isAfter(now.plus(rules.horizon()));
    }

    private static boolean isFree(Instant start, Instant end, List<BusyInterval> busy) {
        return busy.stream().noneMatch(interval -> interval.overlaps(start, end));
    }

    /** See the class comment for how gaps and overlaps are resolved. */
    private static Instant toInstant(LocalDate date, LocalTime time, ZoneId zone, boolean isEnd) {
        LocalDateTime local = date.atTime(time);
        ZoneOffsetTransition transition = zone.getRules().getTransition(local);
        if (transition == null) {
            return local.atZone(zone).toInstant();
        }
        if (transition.isGap()) {
            return transition.getInstant();
        }
        return local.toInstant(isEnd ? transition.getOffsetAfter() : transition.getOffsetBefore());
    }
}
