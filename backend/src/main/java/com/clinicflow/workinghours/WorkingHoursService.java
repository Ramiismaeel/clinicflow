package com.clinicflow.workinghours;

import java.time.DayOfWeek;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clinicflow.common.error.NotFoundException;
import com.clinicflow.staff.StaffMemberService;

import lombok.RequiredArgsConstructor;

/**
 * Weekly working hours of the current tenant's staff. No method takes a tenant id: the tenant
 * filter scopes every read, and {@code TenantScopedEntity} sets {@code tenant_id} on insert.
 * Input is validated by the request DTOs; the database checks repeat the basic rules.
 */
@Service
@RequiredArgsConstructor
public class WorkingHoursService {

    private static final Comparator<WorkingWindow> WEEK_ORDER =
            Comparator.comparing(WorkingWindow::getDayOfWeek).thenComparing(WorkingWindow::getStartTime);

    private final WorkingWindowRepository repository;
    private final StaffMemberService staffMemberService;

    /** @throws NotFoundException if the staff member is unknown or belongs to another tenant */
    @Transactional(readOnly = true)
    public WorkingHoursResponse get(UUID staffId) {
        staffMemberService.requireExists(staffId);
        return WorkingHoursResponse.of(repository.findByStaffIdOrderByDayOfWeekAscStartTimeAsc(staffId));
    }

    /** For slot search: the windows on one weekday, by start time. Empty if the staff member is unknown. */
    @Transactional(readOnly = true)
    public List<WorkingWindow> windowsOn(UUID staffId, DayOfWeek day) {
        return repository.findByStaffIdAndDayOfWeekOrderByStartTimeAsc(staffId, day);
    }

    /**
     * Replaces the staff member's whole week with {@code windows}, in one transaction. The staff
     * row is locked first, so two concurrent replacements cannot mix their windows.
     * <p>
     * Delete-all then insert is safe here: every row has its own generated id and there is no
     * unique key that an old and a new window could share (unlike {@code staff_service}).
     *
     * @throws NotFoundException if the staff member is unknown or belongs to another tenant
     */
    @Transactional
    public WorkingHoursResponse replace(UUID staffId, List<TimeWindow> windows) {
        staffMemberService.lockForUpdate(staffId);

        repository.deleteAll(repository.findByStaffIdOrderByDayOfWeekAscStartTimeAsc(staffId));
        List<WorkingWindow> saved = repository.saveAll(windows.stream()
                .map(window -> new WorkingWindow(
                        staffId, DayOfWeek.of(window.dayOfWeek()), window.start(), window.end()))
                .toList());

        return WorkingHoursResponse.of(saved.stream().sorted(WEEK_ORDER).toList());
    }
}
