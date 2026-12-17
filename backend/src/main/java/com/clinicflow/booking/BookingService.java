package com.clinicflow.booking;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DataAccessException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.clinicflow.common.error.BusinessRuleException;
import com.clinicflow.common.error.ConflictException;
import com.clinicflow.common.error.NotFoundException;
import com.clinicflow.common.persistence.ConstraintViolations;
import com.clinicflow.customer.CustomerService;
import com.clinicflow.service.ServiceOffering;
import com.clinicflow.service.ServiceOfferingService;
import com.clinicflow.staff.StaffMember;
import com.clinicflow.staff.StaffMemberService;
import com.clinicflow.tenant.TenantService;
import com.clinicflow.workinghours.WorkingHoursService;

import lombok.RequiredArgsConstructor;

/**
 * Bookings of the current tenant. No method takes a tenant id: the tenant filter scopes every
 * read, and {@code TenantScopedEntity} sets {@code tenant_id} on insert.
 */
@Service
@RequiredArgsConstructor
public class BookingService {

    static final String SERVICE_NOT_OFFERED = "This staff member does not offer this service.";
    static final String SLOT_NOT_BOOKABLE = "This time cannot be booked. Please pick one of the available times.";
    static final String SLOT_TAKEN = "This time was just booked, please pick another slot.";

    private final BookingRepository bookingRepository;
    private final ServiceOfferingService serviceOfferingService;
    private final StaffMemberService staffMemberService;
    private final WorkingHoursService workingHoursService;
    private final CustomerService customerService;
    private final TenantService tenantService;
    private final SlotCalculator slotCalculator;

    /**
     * Books a slot for a guest.
     * <p>
     * The overlap check gives a clear error in the normal case, but two concurrent requests can
     * both pass it. The database's exclusion constraint then rejects the second one (ADR-002).
     *
     * @throws NotFoundException     if the service or staff member is unknown, inactive or belongs
     *                               to another tenant
     * @throws BusinessRuleException if the staff member does not offer the service, or the start
     *                               is never bookable: off the grid, outside working hours, too
     *                               soon or too far ahead
     * @throws ConflictException     if the staff member is already booked at that time
     */
    @Transactional
    public BookingConfirmation create(CreateBookingRequest request) {
        ServiceOffering service = serviceOfferingService.getActive(request.serviceId());
        StaffMember staff = staffMemberService.getActive(request.staffId());
        if (!staffMemberService.offersService(staff.getId(), service.getId())) {
            throw new BusinessRuleException(SERVICE_NOT_OFFERED);
        }

        ZoneId zone = tenantService.currentTimeZone();
        Instant start = request.startAt().toInstant();
        Duration duration = Duration.ofMinutes(service.getDurationMinutes());

        if (!isBookableStart(staff.getId(), start, duration, zone)) {
            throw new BusinessRuleException(SLOT_NOT_BOOKABLE);
        }
        if (bookingRepository.existsConfirmedOverlap(staff.getId(), start, start.plus(duration))) {
            throw new ConflictException(SLOT_TAKEN);
        }

        UUID customerId = customerService.findOrCreate(request.customer());
        Booking booking = insert(new Booking(staff.getId(), service.getId(), customerId, start, duration));
        return BookingConfirmation.of(booking, service.getName(), staff.getName(), zone, request.customer().name());
    }

    /** @throws ConflictException if another request booked an overlapping time since the check */
    private Booking insert(Booking booking) {
        try {
            // Flush now so the violation is thrown here, not at commit.
            return bookingRepository.saveAndFlush(booking);
        } catch (DataAccessException ex) {
            if (ConstraintViolations.isLostExclusionRace(ex)) {
                throw new ConflictException(SLOT_TAKEN);
            }
            throw ex;
        }
    }

    /**
     * Whether the slot exists at all, ignoring other bookings: those are a 409, not a 422
     * (ADR-006). No working window crosses midnight, so only the start's own local day matters.
     */
    private boolean isBookableStart(UUID staffId, Instant start, Duration duration, ZoneId zone) {
        // First, because atZone overflows for a start at the far end of the supported years.
        if (!slotCalculator.isWithinBookingPeriod(start)) {
            return false;
        }
        LocalDate date = start.atZone(zone).toLocalDate();
        List<LocalWindow> windows = workingHoursService.windowsOn(staffId, date.getDayOfWeek()).stream()
                .map(window -> new LocalWindow(window.getStartTime(), window.getEndTime()))
                .toList();
        return slotCalculator.slots(date, zone, windows, duration, List.of()).contains(start);
    }
}
