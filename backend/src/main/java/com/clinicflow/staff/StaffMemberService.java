package com.clinicflow.staff;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import com.clinicflow.common.error.NotFoundException;
import com.clinicflow.service.ServiceOfferingService;

import lombok.RequiredArgsConstructor;

/**
 * The current tenant's staff and their services. No method takes a tenant id: the tenant filter
 * scopes every read, and {@code TenantScopedEntity} sets {@code tenant_id} on insert.
 */
@Service
@RequiredArgsConstructor
public class StaffMemberService {

    /** Also for another tenant's id: 404, not 403, so ids of other businesses don't leak (ADR-006). */
    public static final String NOT_FOUND = "Staff member not found.";

    private static final Sort BY_NAME = Sort.by(Sort.Order.asc("name").ignoreCase());

    private final StaffMemberRepository staffRepository;
    private final StaffServiceLinkRepository linkRepository;
    private final ServiceOfferingService serviceOfferingService;

    /** Active and inactive staff, sorted by name (case-insensitive), each with its service ids. */
    @Transactional(readOnly = true)
    public List<StaffResponse> list() {
        // One query for all of the tenant's links instead of one per staff member.
        Map<UUID, List<UUID>> servicesByStaff = linkRepository.findAll().stream()
                .collect(Collectors.groupingBy(StaffServiceLink::getStaffId,
                        Collectors.mapping(StaffServiceLink::getServiceId, Collectors.toList())));
        return staffRepository.findAll(BY_NAME).stream()
                .map(staff -> StaffResponse.of(staff, servicesByStaff.getOrDefault(staff.getId(), List.of())))
                .toList();
    }

    /** @throws NotFoundException if the id is unknown or belongs to another tenant */
    @Transactional(readOnly = true)
    public StaffResponse get(UUID id) {
        StaffMember staff = require(id);
        return StaffResponse.of(staff, serviceIdsOf(id));
    }

    @Transactional
    public StaffResponse create(CreateStaffRequest request) {
        StaffMember staff = staffRepository.save(new StaffMember(request.name(), request.title()));
        return StaffResponse.of(staff, List.of());
    }

    /**
     * Replaces the staff member's services with exactly {@code serviceIds}. All or nothing: if one
     * id is not a service of this business, nothing changes.
     * <p>
     * Only the difference is written. Deleting everything and inserting again would fail for a
     * service that stays assigned, because Hibernate flushes inserts before deletes.
     *
     * @throws NotFoundException if the staff member or any service is unknown or belongs to
     *                           another tenant
     */
    @Transactional
    public StaffResponse replaceServices(UUID staffId, List<UUID> serviceIds) {
        StaffMember staff = require(staffId);
        Set<UUID> wanted = new LinkedHashSet<>(serviceIds);
        serviceOfferingService.requireAllExist(wanted);

        List<StaffServiceLink> current = linkRepository.findByStaffId(staffId);
        Set<UUID> kept = current.stream().map(StaffServiceLink::getServiceId).collect(Collectors.toSet());

        linkRepository.deleteAll(current.stream().filter(link -> !wanted.contains(link.getServiceId())).toList());
        linkRepository.saveAll(wanted.stream()
                .filter(serviceId -> !kept.contains(serviceId))
                .map(serviceId -> new StaffServiceLink(staffId, serviceId))
                .toList());

        return StaffResponse.of(staff, List.copyOf(wanted));
    }

    /**
     * For public booking, where an inactive staff member does not exist.
     *
     * @throws NotFoundException if the id is unknown, inactive or belongs to another tenant
     */
    @Transactional(readOnly = true)
    public StaffMember getActive(UUID id) {
        return staffRepository.findByIdAndActiveTrue(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    /**
     * The staff customers can choose for a service, sorted by name.
     *
     * @throws NotFoundException if the service is unknown, inactive or belongs to another tenant
     */
    @Transactional(readOnly = true)
    public List<StaffMember> listActiveOffering(UUID serviceId) {
        return staffRepository.findActiveOffering(serviceOfferingService.getActive(serviceId).getId());
    }

    @Transactional(readOnly = true)
    public boolean offersService(UUID staffId, UUID serviceId) {
        return linkRepository.existsByStaffIdAndServiceId(staffId, serviceId);
    }

    /**
     * For features that hang data off a staff member (working hours).
     *
     * @throws NotFoundException if the id is unknown or belongs to another tenant
     */
    @Transactional(readOnly = true)
    public void requireExists(UUID id) {
        require(id);
    }

    /**
     * Locks the staff member's row until the caller's transaction ends, so concurrent replacements
     * of data that belongs to this staff member (working hours) run one after the other instead of
     * interleaving their deletes and inserts.
     *
     * @throws NotFoundException if the id is unknown or belongs to another tenant
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void lockForUpdate(UUID id) {
        staffRepository.findForUpdateById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    private StaffMember require(UUID id) {
        return staffRepository.findById(id).orElseThrow(() -> new NotFoundException(NOT_FOUND));
    }

    private List<UUID> serviceIdsOf(UUID staffId) {
        return linkRepository.findByStaffId(staffId).stream().map(StaffServiceLink::getServiceId).toList();
    }
}
