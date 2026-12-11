package com.clinicflow.workinghours;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code PUT /api/staff/{id}/working-hours}: the complete new week, in any order. An empty
 * list means the staff member does not work at all.
 */
@NoOverlappingWindows
public record WorkingHoursRequest(
        @NotNull
        @Size(max = WorkingHoursRequest.MAX_WINDOWS, message = WorkingHoursRequest.TOO_MANY)
        List<@NotNull @Valid TimeWindow> windows) {

    /** Sanity limit; a real week has a handful of windows. */
    static final int MAX_WINDOWS = 50;
    static final String TOO_MANY = "Use at most " + MAX_WINDOWS + " windows.";
}
