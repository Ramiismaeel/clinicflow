package com.clinicflow.auth;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clinicflow.common.error.UnauthorizedException;
import com.clinicflow.tenant.Tenant;
import com.clinicflow.tenant.TenantRepository;
import com.clinicflow.tenant.TenantSummary;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class MeService {

    static final String SESSION_INVALID = "Your session is no longer valid. Please log in again.";

    private final AppUserRepository appUserRepository;
    private final TenantRepository tenantRepository;

    /**
     * Load-by-id is safe here: {@code app_user} and {@code tenant} are global tables, the user id
     * comes from the signed token, and the tenant id from that user's own row.
     *
     * @throws UnauthorizedException if the token's user no longer exists
     */
    @Transactional(readOnly = true)
    public MeResponse me(UUID userId) {
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException(SESSION_INVALID));
        // The foreign key guarantees the tenant exists.
        Tenant tenant = tenantRepository.findById(user.getTenantId()).orElseThrow();
        return new MeResponse(user.getId(), user.getEmail(), user.getRole(), TenantSummary.of(tenant));
    }
}
