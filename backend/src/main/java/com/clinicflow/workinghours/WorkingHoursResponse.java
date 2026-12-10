package com.clinicflow.workinghours;

import java.util.List;

/** A staff member's week, sorted by day (Monday first) and start time. */
public record WorkingHoursResponse(List<TimeWindow> windows) {

    /** @param windows already in week order */
    static WorkingHoursResponse of(List<WorkingWindow> windows) {
        return new WorkingHoursResponse(windows.stream().map(TimeWindow::of).toList());
    }
}
