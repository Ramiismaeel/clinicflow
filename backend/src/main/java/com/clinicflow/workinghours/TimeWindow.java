package com.clinicflow.workinghours;

import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.OptBoolean;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * One working window in the API, request and response alike, e.g.
 * {@code {"dayOfWeek": 1, "start": "09:00", "end": "12:00"}}. {@code dayOfWeek} is the ISO number
 * (1 = Monday ... 7 = Sunday); times are {@code HH:mm}, local time in the business's timezone.
 * Parsing is strict ("24:00" or "9:00" are rejected). A window ends on the same day: {@code end}
 * must be after {@code start}, so 23:45 is the latest end.
 */
@EndAfterStart
public record TimeWindow(
        @NotNull
        @Min(value = 1, message = TimeWindow.DAY_MESSAGE)
        @Max(value = 7, message = TimeWindow.DAY_MESSAGE)
        Integer dayOfWeek,

        @NotNull @QuarterHour @JsonFormat(pattern = "HH:mm", lenient = OptBoolean.FALSE)
        LocalTime start,

        @NotNull @QuarterHour @JsonFormat(pattern = "HH:mm", lenient = OptBoolean.FALSE)
        LocalTime end) {

    static final String DAY_MESSAGE = "Use 1 (Monday) to 7 (Sunday).";

    static TimeWindow of(WorkingWindow window) {
        return new TimeWindow(window.getDayOfWeek().getValue(), window.getStartTime(), window.getEndTime());
    }

    /** Day in range and both times set, with start before end; only such windows are checked for overlaps. */
    boolean wellFormed() {
        return dayOfWeek != null && dayOfWeek >= 1 && dayOfWeek <= 7
                && start != null && end != null && start.isBefore(end);
    }
}
