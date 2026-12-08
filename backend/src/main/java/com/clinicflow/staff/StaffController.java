package com.clinicflow.staff;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

/** Owner endpoints; need a valid access token (see {@code SecurityConfig}). Edit and deactivate: CF-34. */
@RestController
@RequestMapping("/api/staff")
@RequiredArgsConstructor
public class StaffController {

    private final StaffMemberService staffMemberService;

    @GetMapping
    public List<StaffResponse> list() {
        return staffMemberService.list();
    }

    @GetMapping("/{id}")
    public StaffResponse get(@PathVariable UUID id) {
        return staffMemberService.get(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StaffResponse create(@Valid @RequestBody CreateStaffRequest request) {
        return staffMemberService.create(request);
    }

    /** Replaces the whole set of services this staff member offers. */
    @PutMapping("/{id}/services")
    public StaffResponse replaceServices(@PathVariable UUID id, @Valid @RequestBody AssignServicesRequest request) {
        return staffMemberService.replaceServices(id, request.serviceIds());
    }
}
