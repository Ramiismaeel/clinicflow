package com.clinicflow.staff;

import java.util.List;
import java.util.UUID;

/** Same shape for list and detail. {@code serviceIds} are sorted, so the order is stable. */
public record StaffResponse(
        UUID id,
        String name,
        String title,
        boolean active,
        List<UUID> serviceIds) {

    static StaffResponse of(StaffMember staff, List<UUID> serviceIds) {
        return new StaffResponse(staff.getId(), staff.getName(), staff.getTitle(), staff.isActive(),
                serviceIds.stream().sorted().toList());
    }
}
