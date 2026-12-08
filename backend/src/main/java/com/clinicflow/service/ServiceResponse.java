package com.clinicflow.service;

import java.util.UUID;

public record ServiceResponse(
        UUID id,
        String name,
        String description,
        int durationMinutes,
        Integer priceCents,
        boolean active) {

    static ServiceResponse of(ServiceOffering service) {
        return new ServiceResponse(service.getId(), service.getName(), service.getDescription(),
                service.getDurationMinutes(), service.getPriceCents(), service.isActive());
    }
}
