package com.clinicflow.tenant;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

/** Public, no login; {@code TenantContextFilter} resolves the slug (or answers 404). */
@RestController
@RequestMapping("/api/public/{slug}")
@RequiredArgsConstructor
public class PublicBusinessController {

    private final TenantService tenantService;

    /** What the booking page shows about the business. No tenant id. */
    public record PublicBusiness(String name, String slug, String timezone) {
    }

    @GetMapping
    public PublicBusiness get() {
        Tenant tenant = tenantService.current();
        return new PublicBusiness(tenant.getName(), tenant.getSlug(), tenant.getTimezone());
    }
}
