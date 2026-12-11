package com.clinicflow.service;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/services}. No tenant id and no {@code active} flag: the tenant comes
 * from the token, and a new service is always active. Unknown JSON properties are ignored.
 */
public record CreateServiceRequest(
        @NotBlank @Size(max = ServiceOffering.NAME_MAX_LENGTH) String name,
        @Size(max = ServiceOffering.DESCRIPTION_MAX_LENGTH) String description,
        @ValidDuration Integer durationMinutes,
        @PositiveOrZero Integer priceCents) {

    /** Runs before validation: surrounding spaces are dropped, and a blank description means none. */
    public CreateServiceRequest {
        name = name == null ? null : name.strip();
        description = description == null || description.isBlank() ? null : description.strip();
    }
}
