package com.clinicflow.auth;

import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clinicflow.common.error.ConflictException;
import com.clinicflow.common.persistence.ConstraintViolations;
import com.clinicflow.tenant.Tenant;
import com.clinicflow.tenant.TenantService;

import lombok.RequiredArgsConstructor;

/**
 * Password registration: creates the business and its owner in one transaction. If any step
 * fails, neither row remains.
 */
@Service
@RequiredArgsConstructor
public class RegistrationService {

    /** Does not say which business uses the email. */
    static final String EMAIL_TAKEN = "An account with this email already exists.";

    /** The rows created by a registration. The caller issues the session after the commit. */
    public record Registration(Tenant tenant, AppUser owner) {
    }

    private final TenantService tenantService;
    private final AppUserRepository appUserRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public Registration register(RegisterRequest request) {
        String email = EmailNormalizer.normalize(request.email());
        // Checked before the tenant insert to avoid needless work; the DB constraint below
        // still catches a concurrent registration with the same email.
        if (appUserRepository.existsByEmail(email)) {
            throw new ConflictException(EMAIL_TAKEN);
        }
        Tenant tenant = tenantService.create(request.businessName(), request.slug(), request.timezone());
        AppUser owner = createPasswordOwner(tenant.getId(), email, request.password());
        return new Registration(tenant, owner);
    }

    private AppUser createPasswordOwner(UUID tenantId, String email, String rawPassword) {
        AppUser owner = AppUser.owner(tenantId, email, passwordEncoder.encode(rawPassword));
        try {
            // Flush now so a unique violation is thrown here, not at commit.
            return appUserRepository.saveAndFlush(owner);
        } catch (DataIntegrityViolationException ex) {
            if (ConstraintViolations.isViolationOf(ex, AppUser.EMAIL_CONSTRAINT)) {
                throw new ConflictException(EMAIL_TAKEN);
            }
            throw ex;
        }
    }
}
