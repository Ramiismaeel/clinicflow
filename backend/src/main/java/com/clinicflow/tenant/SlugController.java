package com.clinicflow.tenant;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Public: lets the registration form check a slug as the user types. */
@RestController
@RequestMapping("/api/slugs")
@RequiredArgsConstructor
public class SlugController {

    private final TenantService tenantService;

    /**
     * Bound as a model attribute (not {@code @RequestParam}) so a bad slug fails with
     * {@code MethodArgumentNotValidException} and gets the same {@code errors} array as
     * request bodies.
     */
    public record SlugQuery(@ValidSlug String slug) {
    }

    public record SlugAvailability(boolean available) {
    }

    @GetMapping("/availability")
    public SlugAvailability availability(@Valid SlugQuery query) {
        return new SlugAvailability(tenantService.isSlugAvailable(query.slug()));
    }
}
