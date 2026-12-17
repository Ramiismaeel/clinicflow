package com.clinicflow.workinghours;

import java.time.DayOfWeek;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Scoped by the tenant filter. Deletes go through loaded entities ({@code deleteAll(entities)}),
 * never bulk {@code delete} queries, which the filter does not cover.
 */
public interface WorkingWindowRepository extends JpaRepository<WorkingWindow, UUID> {

    /** Monday first, then by start time (the column holds the ISO day number). */
    List<WorkingWindow> findByStaffIdOrderByDayOfWeekAscStartTimeAsc(UUID staffId);

    List<WorkingWindow> findByStaffIdAndDayOfWeekOrderByStartTimeAsc(UUID staffId, DayOfWeek dayOfWeek);
}
