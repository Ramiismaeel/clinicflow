package com.clinicflow.workinghours;

import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Owner endpoints; need a valid access token (see {@code SecurityConfig}). */
@RestController
@RequestMapping("/api/staff/{staffId}/working-hours")
@RequiredArgsConstructor
public class WorkingHoursController {

    private final WorkingHoursService workingHoursService;

    @GetMapping
    public WorkingHoursResponse get(@PathVariable UUID staffId) {
        return workingHoursService.get(staffId);
    }

    /** Replaces the whole week; returns it in week order. */
    @PutMapping
    public WorkingHoursResponse replace(@PathVariable UUID staffId, @Valid @RequestBody WorkingHoursRequest request) {
        return workingHoursService.replace(staffId, request.windows());
    }
}
