package com.clinicflow.staff;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/staff}. No tenant id and no {@code active} flag: the tenant comes from
 * the token, and a new staff member is always active. Unknown JSON properties are ignored.
 */
public record CreateStaffRequest(
        @NotBlank @Size(max = StaffMember.NAME_MAX_LENGTH) String name,
        @Size(max = StaffMember.TITLE_MAX_LENGTH) String title) {

    /** Runs before validation: surrounding spaces are dropped, and a blank title means none. */
    public CreateStaffRequest {
        name = name == null ? null : name.strip();
        title = title == null || title.isBlank() ? null : title.strip();
    }
}
