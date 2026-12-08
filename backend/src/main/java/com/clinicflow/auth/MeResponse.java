package com.clinicflow.auth;

import java.util.UUID;

import com.clinicflow.tenant.TenantSummary;

/** Body of {@code GET /api/me}: the logged-in user and their business. */
public record MeResponse(UUID id, String email, Role role, TenantSummary tenant) {
}
