package com.clinicflow.staff;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;

/**
 * Body of {@code PUT /api/staff/{id}/services}: the complete new set of service ids. An empty list
 * removes every assignment; duplicate ids count once.
 */
public record AssignServicesRequest(@NotNull List<@NotNull UUID> serviceIds) {
}
