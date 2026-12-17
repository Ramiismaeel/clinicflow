package com.clinicflow.booking;

import static com.clinicflow.support.TestAccounts.registerTwoTenants;
import static com.clinicflow.support.TestCatalog.createService;
import static com.clinicflow.support.TestCatalog.createStaff;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.clinicflow.service.ServiceOfferingService;
import com.clinicflow.staff.StaffMemberService;
import com.clinicflow.support.IntegrationTest;
import com.clinicflow.support.TestAccounts.Owner;
import com.clinicflow.support.TestAccounts.TwoTenants;
import com.jayway.jsonpath.JsonPath;

/**
 * The read endpoints behind {@code /b/{slug}}. Uses the real clock with a day a week ahead; the
 * exact slot rules are covered by {@link SlotCalculatorTest}. Anna (business A) works 09:00-11:00 on
 * {@link #day} only and offers the 45-minute haircut.
 */
class PublicReadApiIntegrationTest extends IntegrationTest {

    private static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    private final LocalDate day = LocalDate.now(BERLIN).plusDays(7);

    private Owner a;
    private Owner b;
    private String haircut;
    private String anna;

    @BeforeEach
    void setUpBusinesses() throws Exception {
        TwoTenants tenants = registerTwoTenants(mockMvc);
        a = tenants.a();
        b = tenants.b();
        haircut = createService(mockMvc, a, "Haircut", 45);
        anna = createStaff(mockMvc, a, "Anna", day.getDayOfWeek(), "09:00", "11:00", haircut);
    }

    // --- helpers ------------------------------------------------------------------------------

    private ResultActions getServices(Owner business) throws Exception {
        return mockMvc.perform(get("/api/public/{slug}/services", business.slug()));
    }

    private ResultActions getStaff(Owner business, String serviceId) throws Exception {
        return mockMvc.perform(get("/api/public/{slug}/services/{id}/staff", business.slug(), serviceId));
    }

    private ResultActions getAvailability(Owner business, String serviceId, String staffId, Object date)
            throws Exception {
        return mockMvc.perform(get("/api/public/{slug}/availability", business.slug())
                .param("serviceId", serviceId).param("staffId", staffId).param("date", date.toString()));
    }

    private ResultActions book(String startAt) throws Exception {
        return mockMvc.perform(post("/api/public/{slug}/bookings", a.slug())
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"serviceId": "%s", "staffId": "%s", "startAt": "%s",
                         "customer": {"name": "Maya", "email": "maya@example.com"}}"""
                        .formatted(haircut, anna, startAt)));
    }

    /** {@code time} on {@link #day} as the API writes it, with Berlin's offset. */
    private String at(String time) {
        return DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(day.atTime(LocalTime.parse(time)).atZone(BERLIN));
    }

    private void deactivate(String table, String id) {
        jdbc.update("update " + table + " set active = false where id = ?::uuid", id);
    }

    private static void expectProblem(ResultActions result, int status, String detail) throws Exception {
        result.andExpect(status().is(status))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(detail));
    }

    // --- business -----------------------------------------------------------------------------

    @Test
    void businessShowsOnlyNameSlugAndTimezone() throws Exception {
        mockMvc.perform(get("/api/public/{slug}", a.slug()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$.name").value("Business A"))
                .andExpect(jsonPath("$.slug").value(a.slug()))
                .andExpect(jsonPath("$.timezone").value("Europe/Berlin"));
    }

    @Test
    void theSlugDecidesTheBusinessNotTheToken() throws Exception {
        mockMvc.perform(get("/api/public/{slug}", a.slug()).header(HttpHeaders.AUTHORIZATION, b.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Business A"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "/services", "/services/{id}/staff", "/availability"})
    void unknownSlugIs404(String path) throws Exception {
        mockMvc.perform(get("/api/public/no-such-business" + path.replace("{id}", haircut)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("This business does not exist."));
    }

    // --- services -----------------------------------------------------------------------------

    @Test
    void listsActiveServicesByNameWithPublicFieldsOnly() throws Exception {
        mockMvc.perform(post("/api/services")
                        .header(HttpHeaders.AUTHORIZATION, a.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "beard trim", "description": "With hot towel",
                                 "durationMinutes": 15, "priceCents": 1500}"""))
                .andExpect(status().isCreated());
        deactivate("service", createService(mockMvc, a, "Old service", 30));
        createService(mockMvc, b, "Massage of B", 60);

        getServices(a)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("beard trim", "Haircut")))
                .andExpect(jsonPath("$[0].length()").value(5))
                .andExpect(jsonPath("$[0].description").value("With hot towel"))
                .andExpect(jsonPath("$[0].durationMinutes").value(15))
                .andExpect(jsonPath("$[0].priceCents").value(1500))
                .andExpect(jsonPath("$[1].id").value(haircut));
    }

    @Test
    void aBusinessWithoutServicesHasAnEmptyList() throws Exception {
        getServices(b).andExpect(status().isOk()).andExpect(jsonPath("$", empty()));
    }

    // --- staff --------------------------------------------------------------------------------

    @Test
    void listsActiveStaffWhoOfferTheServiceByNameWithPublicFieldsOnly() throws Exception {
        String massage = createService(mockMvc, a, "Massage", 60);
        createStaff(mockMvc, a, "adam", day.getDayOfWeek(), "09:00", "17:00", haircut, massage);
        createStaff(mockMvc, a, "Only Massage", day.getDayOfWeek(), "09:00", "17:00", massage);
        deactivate("staff_member", createStaff(mockMvc, a, "Gone", day.getDayOfWeek(), "09:00", "17:00", haircut));
        jdbc.update("update staff_member set title = 'Senior stylist' where id = ?::uuid", anna);

        getStaff(a, haircut)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("adam", "Anna")))
                .andExpect(jsonPath("$[1].length()").value(3))
                .andExpect(jsonPath("$[1].id").value(anna))
                .andExpect(jsonPath("$[1].title").value("Senior stylist"));
    }

    @Test
    void staffOfAnUnknownInactiveOrForeignServiceIs404() throws Exception {
        String serviceOfB = createService(mockMvc, b, "Haircut", 45);
        createStaff(mockMvc, b, "Bea", day.getDayOfWeek(), "09:00", "17:00", serviceOfB);
        String inactive = createService(mockMvc, a, "Old service", 30);
        deactivate("service", inactive);

        for (String id : List.of(serviceOfB, inactive, UUID.randomUUID().toString())) {
            expectProblem(getStaff(a, id), 404, ServiceOfferingService.NOT_FOUND);
        }
    }

    // --- availability -------------------------------------------------------------------------

    @Test
    void returnsTheSlotsOfTheDayWithTheBusinessOffset() throws Exception {
        getAvailability(a, haircut, anna, day)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$.slots", contains(
                        at("09:00"), at("09:15"), at("09:30"), at("09:45"), at("10:00"), at("10:15"))));
    }

    @Test
    void confirmedBookingsBlockTheirTimeAndCancelledOnesDoNot() throws Exception {
        book(at("09:45")).andExpect(status().isCreated());

        // 45 minutes must end by 09:45 or start from 10:30; only 09:00 fits.
        getAvailability(a, haircut, anna, day)
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$.slots", contains(at("09:00"))));

        jdbc.update("update booking set status = 'CANCELLED'");
        getAvailability(a, haircut, anna, day).andExpect(jsonPath("$.slots.length()").value(6));
    }

    @Test
    void bookingsThatReachIntoTheDaysWindowFromOutsideStillCount() throws Exception {
        // Stored directly: they cross the edges of 09:00-11:00, as after a change of working hours.
        UUID customer = UUID.randomUUID();
        jdbc.update("insert into customer (id, tenant_id, name, email) values (?, ?, 'Maya', 'maya@example.com')",
                customer, a.tenantId());
        insertBooking(customer, "08:30", "09:15");
        insertBooking(customer, "10:45", "11:30");

        getAvailability(a, haircut, anna, day)
                .andExpect(jsonPath("$.slots", contains(at("09:15"), at("09:30"), at("09:45"), at("10:00"))));
    }

    private void insertBooking(UUID customerId, String start, String end) {
        jdbc.update("""
                        insert into booking (id, tenant_id, staff_id, service_id, customer_id, start_at, end_at, status)
                        values (?, ?, ?::uuid, ?::uuid, ?, ?::timestamptz, ?::timestamptz, 'CONFIRMED')""",
                UUID.randomUUID(), a.tenantId(), anna, haircut, customerId, at(start), at(end));
    }

    @Test
    void anotherStaffMembersBookingsDoNotMatter() throws Exception {
        String chris = createStaff(mockMvc, a, "Chris", day.getDayOfWeek(), "09:00", "11:00", haircut);
        book(at("09:45")).andExpect(status().isCreated());

        getAvailability(a, haircut, chris, day).andExpect(jsonPath("$.slots.length()").value(6));
    }

    /** Ties the two endpoints together: what is offered can be booked, until nothing is left. */
    @Test
    void everyReturnedSlotCanBeBookedAndThenDisappears() throws Exception {
        int booked = 0;
        for (List<String> slots = slots(); !slots.isEmpty(); slots = slots()) {
            book(slots.getFirst()).andExpect(status().isCreated());
            assertThat(slots()).doesNotContain(slots.getFirst());
            booked++;
        }
        assertThat(booked).as("two 45-minute bookings fit in two hours").isEqualTo(2);
    }

    private List<String> slots() throws Exception {
        return JsonPath.read(getAvailability(a, haircut, anna, day)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString(), "$.slots");
    }

    @ParameterizedTest
    @CsvSource({"-14, in the past", "35, beyond the horizon", "1, not a working day"})
    void aDayWithoutBookableTimesIsAnEmptyList(int daysLater, String reason) throws Exception {
        getAvailability(a, haircut, anna, day.plusDays(daysLater))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slots", empty()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"+999999999-12-31", "-999999999-01-01"})
    void anAbsurdDateIsNotA500(String date) throws Exception {
        // Works every day, so the calculator really runs for this date.
        jdbc.update("delete from working_hours");
        jdbc.update("""
                        insert into working_hours (id, tenant_id, staff_id, day_of_week, start_time, end_time)
                        select gen_random_uuid(), ?, ?::uuid, d, '00:00', '23:45' from generate_series(1, 7) d""",
                a.tenantId(), anna);

        getAvailability(a, haircut, anna, date)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.slots", empty()));
    }

    @ParameterizedTest
    @CsvSource({
            "serviceId, not-a-uuid", "staffId, not-a-uuid",
            "date, 2027-02-30", "date, 12.01.2027", "date, tomorrow", "date, ''"})
    void anInvalidParameterIs400WithoutInternals(String name, String value) throws Exception {
        Map<String, String> params = new HashMap<>(
                Map.of("serviceId", haircut, "staffId", anna, "date", day.toString()));
        params.put(name, value);

        getAvailability(a, params.get("serviceId"), params.get("staffId"), params.get("date"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail", containsString(name)))
                .andExpect(content().string(not(containsString("java."))));
    }

    @Test
    void missingParametersAre400() throws Exception {
        mockMvc.perform(get("/api/public/{slug}/availability", a.slug()))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void staffWhoDoesNotOfferTheServiceIs422() throws Exception {
        String massage = createService(mockMvc, a, "Massage", 60);

        expectProblem(getAvailability(a, massage, anna, day), 422, BookingService.SERVICE_NOT_OFFERED);
    }

    @Test
    void inactiveServiceOrStaffIs404() throws Exception {
        deactivate("staff_member", anna);
        expectProblem(getAvailability(a, haircut, anna, day), 404, StaffMemberService.NOT_FOUND);

        deactivate("service", haircut);
        expectProblem(getAvailability(a, haircut, anna, day), 404, ServiceOfferingService.NOT_FOUND);
    }

    @Test
    void anotherBusinesssServiceOrStaffIs404() throws Exception {
        String serviceOfB = createService(mockMvc, b, "Haircut", 45);
        String staffOfB = createStaff(mockMvc, b, "Bea", day.getDayOfWeek(), "09:00", "17:00", serviceOfB);

        expectProblem(getAvailability(a, serviceOfB, anna, day), 404, ServiceOfferingService.NOT_FOUND);
        expectProblem(getAvailability(a, haircut, staffOfB, day), 404, StaffMemberService.NOT_FOUND);
        expectProblem(getAvailability(a, serviceOfB, staffOfB, day), 404, ServiceOfferingService.NOT_FOUND);
    }
}
