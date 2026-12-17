package com.clinicflow.staff;

import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import lombok.RequiredArgsConstructor;

/** Public, no login; {@code TenantContextFilter} turns the slug into the current tenant. */
@RestController
@RequestMapping("/api/public/{slug}/services/{serviceId}/staff")
@RequiredArgsConstructor
public class PublicStaffController {

    private final StaffMemberService staffMemberService;

    /** A bookable staff member. The id is what a booking request sends back. */
    public record PublicStaff(UUID id, String name, String title) {

        static PublicStaff of(StaffMember staff) {
            return new PublicStaff(staff.getId(), staff.getName(), staff.getTitle());
        }
    }

    @GetMapping
    public List<PublicStaff> list(@PathVariable UUID serviceId) {
        return staffMemberService.listActiveOffering(serviceId).stream().map(PublicStaff::of).toList();
    }
}
