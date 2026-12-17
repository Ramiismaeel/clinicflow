package com.clinicflow.booking;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

/**
 * Unit tests with a fixed clock. Everything uses Europe/Paris (UTC+1, UTC+2 in summer), so code
 * that falls back to the JVM or UTC timezone gets wrong instants. 2027 DST changes in Paris:
 * spring forward on 28 March (02:00 → 03:00), fall back on 31 October (03:00 → 02:00).
 */
class SlotCalculatorTest {

    private static final ZoneId PARIS = ZoneId.of("Europe/Paris");
    private static final Duration MIN_30 = Duration.ofMinutes(30);
    private static final Duration MIN_45 = Duration.ofMinutes(45);
    private static final Duration HOUR = Duration.ofHours(1);

    /** An ordinary Wednesday in winter (UTC+1). */
    private static final LocalDate DAY = LocalDate.of(2027, 3, 10);
    /** Nine days before {@link #DAY}: no notice or horizon limit applies. */
    private static final String CALM_NOW = "2027-03-01T00:00:00Z";

    // --- grid and windows ---

    @Test
    void slotsStepFifteenMinutesAndTheServiceMustEndByTheWindowEnd() {
        List<Instant> slots = calculatorAt(CALM_NOW).slots(DAY, PARIS, List.of(window("09:00", "12:00")), HOUR, List.of());

        assertThat(slots).containsExactlyElementsOf(everyQuarter(DAY, "09:00", "11:00"));
    }

    @Test
    void aServiceThatDoesNotFitAtTheEndIsCutOff() {
        SlotCalculator calculator = calculatorAt(CALM_NOW);

        assertThat(calculator.slots(DAY, PARIS, List.of(window("09:00", "10:00")), MIN_45, List.of()))
                .containsExactlyElementsOf(local(DAY, "09:00", "09:15"));
        assertThat(calculator.slots(DAY, PARIS, List.of(window("09:00", "10:00")), HOUR, List.of()))
                .containsExactlyElementsOf(local(DAY, "09:00"));
        assertThat(calculator.slots(DAY, PARIS, List.of(window("09:00", "09:30")), HOUR, List.of()))
                .isEmpty();
    }

    @Test
    void severalWindowsAreSortedAndNoSlotSpansTheBreak() {
        List<LocalWindow> windows = List.of(window("13:00", "17:00"), window("09:00", "12:00"));

        List<Instant> slots = calculatorAt(CALM_NOW).slots(DAY, PARIS, windows, HOUR, List.of());

        List<Instant> expected = new ArrayList<>(everyQuarter(DAY, "09:00", "11:00"));
        expected.addAll(everyQuarter(DAY, "13:00", "16:00"));
        assertThat(slots).containsExactlyElementsOf(expected);
    }

    @Test
    void noWindowsMeansNoSlots() {
        assertThat(calculatorAt(CALM_NOW).slots(DAY, PARIS, List.of(), HOUR, List.of())).isEmpty();
    }

    // --- busy intervals ---

    @Test
    void slotsOverlappingABookingAreDroppedButTouchingOnesStay() {
        List<BusyInterval> busy = List.of(busy(DAY, "10:00", "11:00"));

        List<Instant> slots = calculatorAt(CALM_NOW).slots(DAY, PARIS, List.of(window("09:00", "12:00")), HOUR, busy);

        assertThat(slots).containsExactlyElementsOf(local(DAY, "09:00", "11:00"));
    }

    @Test
    void severalBookingsInAnyOrderAreAllRespected() {
        List<BusyInterval> busy = List.of(busy(DAY, "11:00", "11:30"), busy(DAY, "09:00", "09:30"));

        List<Instant> slots = calculatorAt(CALM_NOW).slots(DAY, PARIS, List.of(window("09:00", "12:00")), MIN_30, busy);

        assertThat(slots).containsExactlyElementsOf(local(DAY, "09:30", "09:45", "10:00", "10:15", "10:30", "11:30"));
    }

    // --- notice and horizon ---

    @Test
    void aSlotMustStartAtLeastOneHourFromNow() {
        SlotCalculator calculator = calculatorAt(paris(DAY, "09:20"));

        List<Instant> slots = calculator.slots(DAY, PARIS, List.of(window("09:00", "12:00")), HOUR, List.of());

        assertThat(slots).containsExactlyElementsOf(local(DAY, "10:30", "10:45", "11:00"));
    }

    @Test
    void aSlotExactlyOneHourFromNowIsBookable() {
        SlotCalculator calculator = calculatorAt(paris(DAY, "09:00"));

        List<Instant> slots = calculator.slots(DAY, PARIS, List.of(window("09:00", "12:00")), HOUR, List.of());

        assertThat(slots).containsExactlyElementsOf(everyQuarter(DAY, "10:00", "11:00"));
    }

    @Test
    void aSlotMayStartAtMostThirtyDaysFromNowInclusive() {
        // now = 1 Feb 2027 10:00 Paris, so the horizon is 3 Mar 2027 10:00 Paris (no DST change between).
        SlotCalculator calculator = calculatorAt("2027-02-01T09:00:00Z");
        List<LocalWindow> windows = List.of(window("09:00", "12:00"));
        LocalDate lastDay = LocalDate.of(2027, 3, 3);

        assertThat(calculator.slots(lastDay, PARIS, windows, HOUR, List.of()))
                .containsExactlyElementsOf(everyQuarter(lastDay, "09:00", "10:00"));
        assertThat(calculator.slots(lastDay.plusDays(1), PARIS, windows, HOUR, List.of())).isEmpty();
    }

    @Test
    void aPastDateHasNoSlots() {
        assertThat(calculatorAt(CALM_NOW).slots(DAY.minusDays(10), PARIS, List.of(window("09:00", "12:00")), HOUR, List.of()))
                .isEmpty();
    }

    @Test
    void bookingPeriodIsInclusiveAndHandlesExtremeInstants() {
        Instant now = Instant.parse(CALM_NOW);
        SlotCalculator calculator = calculatorAt(CALM_NOW);

        assertThat(calculator.isWithinBookingPeriod(now.plus(HOUR))).isTrue();
        assertThat(calculator.isWithinBookingPeriod(now.plus(HOUR).minusMillis(1))).isFalse();
        assertThat(calculator.isWithinBookingPeriod(now.plus(Duration.ofDays(30)))).isTrue();
        assertThat(calculator.isWithinBookingPeriod(now.plus(Duration.ofDays(30)).plusMillis(1))).isFalse();
        assertThat(calculator.isWithinBookingPeriod(Instant.MIN)).isFalse();
        assertThat(calculator.isWithinBookingPeriod(Instant.MAX)).isFalse();
    }

    // --- daylight saving time ---

    @Test
    void springForwardWindowLosesTheMissingHour() {
        LocalDate springForward = LocalDate.of(2027, 3, 28);

        List<Instant> slots = calculatorAt("2027-03-20T00:00:00Z")
                .slots(springForward, PARIS, List.of(window("01:00", "04:00")), HOUR, List.of());

        // 01:00 CET to 04:00 CEST is two real hours; 02:xx does not exist.
        assertThat(slots).containsExactlyElementsOf(offsets(
                "2027-03-28T01:00+01:00", "2027-03-28T01:15+01:00", "2027-03-28T01:30+01:00",
                "2027-03-28T01:45+01:00", "2027-03-28T03:00+02:00"));
    }

    @Test
    void springForwardBoundaryInTheGapMovesToTheTransition() {
        LocalDate springForward = LocalDate.of(2027, 3, 28);
        SlotCalculator calculator = calculatorAt("2027-03-20T00:00:00Z");

        // 02:00–02:45 never shows on the clock that night.
        assertThat(calculator.slots(springForward, PARIS, List.of(window("02:00", "02:45")), MIN_30, List.of()))
                .isEmpty();
        // 02:30 → 03:00 CEST, so the window is 03:00–04:00 CEST.
        assertThat(calculator.slots(springForward, PARIS, List.of(window("02:30", "04:00")), HOUR, List.of()))
                .containsExactlyElementsOf(offsets("2027-03-28T03:00+02:00"));
    }

    @Test
    void localWorkingHoursStayAtTheSameWallClockTimeAcrossTheChange() {
        SlotCalculator calculator = calculatorAt("2027-03-20T00:00:00Z");
        List<LocalWindow> windows = List.of(window("09:00", "10:00"));

        assertThat(calculator.slots(LocalDate.of(2027, 3, 27), PARIS, windows, HOUR, List.of()))
                .containsExactly(Instant.parse("2027-03-27T08:00:00Z"));
        assertThat(calculator.slots(LocalDate.of(2027, 3, 28), PARIS, windows, HOUR, List.of()))
                .containsExactly(Instant.parse("2027-03-28T07:00:00Z"));
    }

    @Test
    void fallBackWindowGainsAnHourAndTheRepeatedTimesAppearTwice() {
        LocalDate fallBack = LocalDate.of(2027, 10, 31);

        List<Instant> slots = calculatorAt("2027-10-20T00:00:00Z")
                .slots(fallBack, PARIS, List.of(window("01:00", "04:00")), HOUR, List.of());

        // 01:00 CEST to 04:00 CET is four real hours.
        assertThat(slots).containsExactlyElementsOf(offsets(
                "2027-10-31T01:00+02:00", "2027-10-31T01:15+02:00", "2027-10-31T01:30+02:00",
                "2027-10-31T01:45+02:00", "2027-10-31T02:00+02:00", "2027-10-31T02:15+02:00",
                "2027-10-31T02:30+02:00", "2027-10-31T02:45+02:00", "2027-10-31T02:00+01:00",
                "2027-10-31T02:15+01:00", "2027-10-31T02:30+01:00", "2027-10-31T02:45+01:00",
                "2027-10-31T03:00+01:00"));
    }

    @Test
    void fallBackRepeatedEndUsesTheLaterOccurrence() {
        LocalDate fallBack = LocalDate.of(2027, 10, 31);

        List<Instant> slots = calculatorAt("2027-10-20T00:00:00Z")
                .slots(fallBack, PARIS, List.of(window("01:00", "02:30")), HOUR, List.of());

        // The window ends at the second 02:30 (+01:00), so a 60-minute slot can still start at the first 02:30.
        assertThat(slots).containsExactlyElementsOf(offsets(
                "2027-10-31T01:00+02:00", "2027-10-31T01:15+02:00", "2027-10-31T01:30+02:00",
                "2027-10-31T01:45+02:00", "2027-10-31T02:00+02:00", "2027-10-31T02:15+02:00",
                "2027-10-31T02:30+02:00"));
    }

    @Test
    void fallBackRepeatedStartUsesTheEarlierOccurrence() {
        LocalDate fallBack = LocalDate.of(2027, 10, 31);

        List<Instant> slots = calculatorAt("2027-10-20T00:00:00Z")
                .slots(fallBack, PARIS, List.of(window("02:30", "04:00")), HOUR, List.of());

        // From the first 02:30 (+02:00) to 04:00 CET: 2.5 real hours, so 7 slots.
        assertThat(slots).hasSize(7);
        assertThat(slots.getFirst()).isEqualTo(OffsetDateTime.parse("2027-10-31T02:30+02:00").toInstant());
        assertThat(slots.getLast()).isEqualTo(OffsetDateTime.parse("2027-10-31T03:00+01:00").toInstant());
    }

    // --- rules and input checks ---

    @Test
    void customRulesAreApplied() {
        SlotRules rules = new SlotRules(MIN_30, Duration.ZERO, Duration.ofDays(365));
        SlotCalculator calculator = new SlotCalculator(Clock.fixed(Instant.parse(CALM_NOW), ZoneOffset.UTC), rules);

        assertThat(calculator.slots(DAY, PARIS, List.of(window("09:00", "12:00")), HOUR, List.of()))
                .containsExactlyElementsOf(local(DAY, "09:00", "09:30", "10:00", "10:30", "11:00"));
    }

    @Test
    void invalidInputIsRejected() {
        SlotCalculator calculator = calculatorAt(CALM_NOW);
        List<LocalWindow> windows = List.of(window("09:00", "12:00"));

        assertThatThrownBy(() -> calculator.slots(DAY, PARIS, windows, Duration.ZERO, List.of()))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> window("10:00", "09:00")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> window("10:00", "10:00")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> busy(DAY, "10:00", "10:00")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SlotRules(Duration.ZERO, HOUR, Duration.ofDays(30)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SlotRules(MIN_30, HOUR.negated(), Duration.ofDays(30)))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new SlotRules(MIN_30, Duration.ofDays(2), Duration.ofDays(1)))
                .isInstanceOf(IllegalArgumentException.class);
    }

    // --- helpers ---

    private static SlotCalculator calculatorAt(String instant) {
        return calculatorAt(Instant.parse(instant));
    }

    /** The clock's own zone is UTC on purpose: the calculator must only use the tenant zone. */
    private static SlotCalculator calculatorAt(Instant now) {
        return new SlotCalculator(Clock.fixed(now, ZoneOffset.UTC), SlotRules.DEFAULT);
    }

    private static LocalWindow window(String start, String end) {
        return new LocalWindow(LocalTime.parse(start), LocalTime.parse(end));
    }

    private static BusyInterval busy(LocalDate date, String start, String end) {
        return new BusyInterval(paris(date, start), paris(date, end));
    }

    /** A wall-clock time in Paris on a day without a DST change. */
    private static Instant paris(LocalDate date, String time) {
        return date.atTime(LocalTime.parse(time)).atZone(PARIS).toInstant();
    }

    private static List<Instant> local(LocalDate date, String... times) {
        return Arrays.stream(times).map(time -> paris(date, time)).toList();
    }

    /** Every quarter hour from {@code first} to {@code last}, both inclusive. */
    private static List<Instant> everyQuarter(LocalDate date, String first, String last) {
        List<Instant> result = new ArrayList<>();
        for (LocalTime t = LocalTime.parse(first); !t.isAfter(LocalTime.parse(last)); t = t.plusMinutes(15)) {
            result.add(date.atTime(t).atZone(PARIS).toInstant());
        }
        return result;
    }

    private static List<Instant> offsets(String... offsetDateTimes) {
        return Arrays.stream(offsetDateTimes).map(s -> OffsetDateTime.parse(s).toInstant()).toList();
    }
}
