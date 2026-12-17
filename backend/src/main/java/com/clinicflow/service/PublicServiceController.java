package com.clinicflow.service;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

/** Public, no login; {@code TenantContextFilter} turns the slug into the current tenant. */
@RestController
@RequestMapping("/api/public/{slug}/services")
@RequiredArgsConstructor
public class PublicServiceController {

    private final ServiceOfferingService serviceOfferingService;

    /** A bookable service. The id is what a booking request sends back. */
    public record PublicService(UUID id, String name, String description, int durationMinutes, Integer priceCents) {

        static PublicService of(ServiceOffering service) {
            return new PublicService(service.getId(), service.getName(), service.getDescription(),
                    service.getDurationMinutes(), service.getPriceCents());
        }
    }

    @GetMapping
    public List<PublicService> list() {
        return serviceOfferingService.listActive().stream().map(PublicService::of).toList();
    }
}
