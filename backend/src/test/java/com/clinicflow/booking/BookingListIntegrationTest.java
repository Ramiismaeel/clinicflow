package com.clinicflow.booking;

import static com.clinicflow.support.TestAccounts.registerTwoTenants;
import static com.clinicflow.support.TestCatalog.createService;
import static com.clinicflow.support.TestCatalog.createStaff;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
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

import com.clinicflow.support.IntegrationTest;
import com.clinicflow.support.TestAccounts.Owner;
import com.clinicflow.support.TestAccounts.TwoTenants;
import com.jayway.jsonpath.JsonPath;

import jakarta.persistence.EntityManagerFactory;

/**
 * The owner's booking list and detail. Most bookings are inserted directly, so they can be in the
 * past, at midnight or cancelled. Both businesses are in Berlin.
 */
class BookingListIntegrationTest extends IntegrationTest {

    private static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private EntityManagerFactory entityManagerFactory;

    private final LocalDate today = LocalDate.now(BERLIN);

    private Owner a;
    private Owner b;
    private String haircut;
    private String anna;
    private UUID maya;

    @BeforeEach
    void setUpBusinesses() throws Exception {
        TwoTenants tenants = registerTwoTenants(mockMvc);
        a = tenants.a();
        b = tenants.b();
        haircut = createService(mockMvc, a, "Haircut", 45);
        anna = createStaff(mockMvc, a, "Anna", today.plusDays(2).getDayOfWeek(), "09:00", "17:00", haircut);
        maya = insertCustomer(a, "Maya", "maya@example.com", "+49 30 1234");
    }

    // --- helpers ------------------------------------------------------------------------------

    /** @param params alternating names and values */
    private ResultActions list(Owner owner, Object... params) throws Exception {
        var request = get("/api/bookings").header(HttpHeaders.AUTHORIZATION, owner.bearer());
        for (int i = 0; i < params.length; i += 2) {
            request.param(params[i].toString(), params[i + 1].toString());
        }
        return mockMvc.perform(request);
    }

    private ResultActions detail(Owner owner, Object id) throws Exception {
        return mockMvc.perform(get("/api/bookings/{id}", id).header(HttpHeaders.AUTHORIZATION, owner.bearer()));
    }

    private UUID insertCustomer(Owner owner, String name, String email, String phone) {
        UUID id = UUID.randomUUID();
        jdbc.update("insert into customer (id, tenant_id, name, email, phone) values (?, ?, ?, ?, ?)",
                id, owner.tenantId(), name, email, phone);
        return id;
    }

    private String insertBooking(Owner owner, String staffId, String serviceId, UUID customerId,
                                 LocalDateTime start, String status) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
                        insert into booking (id, tenant_id, staff_id, service_id, customer_id, start_at, end_at, status)
                        values (?, ?, ?::uuid, ?::uuid, ?, ?::timestamptz, ?::timestamptz, ?)""",
                id, owner.tenantId(), staffId, serviceId, customerId,
                iso(start), iso(start.plusMinutes(45)), status);
        return id.toString();
    }

    /** A confirmed haircut with Anna for Maya. */
    private String insertBooking(LocalDateTime start) {
        return insertBooking(a, anna, haircut, maya, start, "CONFIRMED");
    }

    private static LocalDateTime at(LocalDate day, String time) {
        return day.atTime(LocalTime.parse(time));
    }

    /** As the API writes it, with Berlin's offset on that day. */
    private static String iso(LocalDateTime local) {
        return DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(local.atZone(BERLIN));
    }

    private static void expectIds(ResultActions result, String... ids) throws Exception {
        result.andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", equalTo(List.of(ids))))
                .andExpect(jsonPath("$.page.totalElements").value(ids.length));
    }

    private static void expectProblem(ResultActions result, int status, String detail) throws Exception {
        result.andExpect(status().is(status))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(detail));
    }

    // --- content ------------------------------------------------------------------------------

    @Test
    void aBookingFromThePublicPageShowsUpWithEverythingTheOwnerNeeds() throws Exception {
        LocalDateTime start = at(today.plusDays(2), "09:00");
        mockMvc.perform(post("/api/public/{slug}/bookings", a.slug())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"serviceId": "%s", "staffId": "%s", "startAt": "%s",
                                 "customer": {"name": "Noor", "email": "noor@example.com", "phone": "0170 1"}}"""
                                .formatted(haircut, anna, iso(start))))
                .andExpect(status().isCreated());

        String body = list(a)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].length()").value(9))
                .andExpect(jsonPath("$.content[0].startAt").value(iso(start)))
                .andExpect(jsonPath("$.content[0].endAt").value(iso(start.plusMinutes(45))))
                .andExpect(jsonPath("$.content[0].status").value("CONFIRMED"))
                .andExpect(jsonPath("$.content[0].serviceName").value("Haircut"))
                .andExpect(jsonPath("$.content[0].staffName").value("Anna"))
                .andExpect(jsonPath("$.content[0].customerName").value("Noor"))
                .andExpect(jsonPath("$.content[0].customerEmail").value("noor@example.com"))
                .andExpect(jsonPath("$.content[0].customerPhone").value("0170 1"))
                .andReturn().getResponse().getContentAsString();

        // The detail is the same object as the list item.
        String detail = detail(a, JsonPath.read(body, "$.content[0].id"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat((Object) JsonPath.read(detail, "$")).isEqualTo(JsonPath.read(body, "$.content[0]"));
    }

    @Test
    void aMissingPhoneIsNull() throws Exception {
        UUID noPhone = insertCustomer(a, "Noor", "noor@example.com", null);
        String id = insertBooking(a, anna, haircut, noPhone, at(today, "09:00"), "CONFIRMED");

        detail(a, id).andExpect(status().isOk()).andExpect(jsonPath("$.customerPhone", nullValue()));
    }

    @Test
    void bookingsOfDeactivatedStaffAndServicesStayVisible() throws Exception {
        String id = insertBooking(at(today, "09:00"));
        jdbc.update("update staff_member set active = false");
        jdbc.update("update service set active = false");

        expectIds(list(a), id);
        detail(a, id).andExpect(status().isOk());
    }

    @Test
    void eachTimeHasTheOffsetOfItsOwnDay() throws Exception {
        insertBooking(LocalDateTime.parse("2026-03-28T09:00"));
        insertBooking(LocalDateTime.parse("2026-03-29T09:00")); // clocks went forward at 02:00

        list(a, "from", "2026-03-28", "to", "2026-03-29")
                .andExpect(jsonPath("$.content[*].startAt",
                        contains("2026-03-28T09:00:00+01:00", "2026-03-29T09:00:00+02:00")));
    }

    // --- date range ---------------------------------------------------------------------------

    @Test
    void theRangeIncludesBothDaysFromMidnightToMidnightInTheBusinessTimezone() throws Exception {
        LocalDate from = LocalDate.parse("2026-07-01");
        LocalDate to = LocalDate.parse("2026-07-03");
        // In UTC, midnight in Berlin is still the day before: a UTC range would get all four wrong.
        insertBooking(at(from.minusDays(1), "23:15"));
        String first = insertBooking(at(from, "00:00"));
        String last = insertBooking(at(to, "23:15"));
        insertBooking(at(to.plusDays(1), "00:00"));

        expectIds(list(a, "from", from, "to", to), first, last);
    }

    @Test
    void withoutDatesItIsTodayUntilSevenDaysAhead() throws Exception {
        insertBooking(at(today.minusDays(1), "23:15"));
        String first = insertBooking(at(today, "00:00"));
        String last = insertBooking(at(today.plusDays(7), "23:15"));
        insertBooking(at(today.plusDays(8), "00:00"));

        expectIds(list(a), first, last);
        expectIds(list(a, "from", today), first, last);
        expectIds(list(a, "to", today), first);
    }

    @Test
    void aMissingEndIsSevenDaysAfterTheStart() throws Exception {
        String last = insertBooking(at(LocalDate.parse("2026-07-08"), "23:15"));
        insertBooking(at(LocalDate.parse("2026-07-09"), "00:00"));

        expectIds(list(a, "from", "2026-07-01"), last);
    }

    @Test
    void aSingleDayAndTheLongestRangeAreAllowed() throws Exception {
        LocalDate from = LocalDate.parse("2026-07-01");
        String first = insertBooking(at(from, "09:00"));
        String last = insertBooking(at(from.plusDays(62), "09:00"));

        expectIds(list(a, "from", from, "to", from), first);
        expectIds(list(a, "from", from, "to", from.plusDays(62)), first, last);
    }

    @Test
    void anInvalidRangeIs400() throws Exception {
        expectProblem(list(a, "from", "2026-07-02", "to", "2026-07-01"), 400, BookingQueryService.RANGE_REVERSED);
        // The start defaults to today.
        expectProblem(list(a, "to", today.minusDays(1)), 400, BookingQueryService.RANGE_REVERSED);
        expectProblem(list(a, "from", "2026-07-01", "to", "2026-09-02"), 400, BookingQueryService.RANGE_TOO_LONG);
    }

    @ParameterizedTest
    @CsvSource({
            "from, +999999999-12-31", "from, -999999999-01-01", "from, 1999-12-31", "from, 2999-12-31",
            "to,   +999999999-12-31", "to,   -999999999-01-01"})
    void anAbsurdDateIs400(String name, String value) throws Exception {
        expectProblem(list(a, name, value), 400, BookingQueryService.DATE_OUT_OF_RANGE);
    }

    // --- filters ------------------------------------------------------------------------------

    @Test
    void filtersByStatusAndStaff() throws Exception {
        String chris = createStaff(mockMvc, a, "Chris", today.getDayOfWeek(), "09:00", "17:00", haircut);
        String annaConfirmed = insertBooking(at(today, "09:00"));
        String annaCancelled = insertBooking(a, anna, haircut, maya, at(today, "10:00"), "CANCELLED");
        String chrisConfirmed = insertBooking(a, chris, haircut, maya, at(today, "11:00"), "CONFIRMED");

        expectIds(list(a), annaConfirmed, annaCancelled, chrisConfirmed);
        expectIds(list(a, "status", "CONFIRMED"), annaConfirmed, chrisConfirmed);
        expectIds(list(a, "status", "CANCELLED"), annaCancelled);
        expectIds(list(a, "staffId", anna), annaConfirmed, annaCancelled);
        expectIds(list(a, "staffId", anna, "status", "CONFIRMED"), annaConfirmed);
        expectIds(list(a, "staffId", UUID.randomUUID()));
    }

    // --- order and pages ----------------------------------------------------------------------

    @Test
    void pagesAreSortedByStartAndReportTheTotal() throws Exception {
        String third = insertBooking(at(today.plusDays(1), "08:00"));
        String first = insertBooking(at(today, "09:00"));
        String second = insertBooking(at(today, "10:00"));

        list(a, "size", 2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", contains(first, second)))
                .andExpect(jsonPath("$.page.size").value(2))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.page.totalPages").value(2));
        list(a, "size", 2, "page", 1)
                .andExpect(jsonPath("$.content[*].id", contains(third)))
                .andExpect(jsonPath("$.page.totalElements").value(3));
        list(a, "size", 2, "page", 2)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", empty()))
                .andExpect(jsonPath("$.page.totalElements").value(3));
    }

    @Test
    void bookingsAtTheSameTimeAreNeitherRepeatedNorSkippedAcrossPages() throws Exception {
        List<String> inserted = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            String staff = createStaff(mockMvc, a, "Staff " + i, today.getDayOfWeek(), "09:00", "17:00", haircut);
            inserted.add(insertBooking(a, staff, haircut, maya, at(today, "09:00"), "CONFIRMED"));
        }

        List<String> seen = new ArrayList<>();
        for (int page = 0; page < 6; page++) {
            String body = list(a, "size", 1, "page", page).andReturn().getResponse().getContentAsString();
            seen.add(JsonPath.read(body, "$.content[0].id"));
        }
        // A UUID's text sorts like the uuid column does.
        assertThat(seen).containsExactlyElementsOf(inserted.stream().sorted().toList());
    }

    @Test
    void thePageSizeIsTwentyUnlessGivenAndAtMostAHundred() throws Exception {
        list(a).andExpect(jsonPath("$.page.size").value(20));
        list(a, "size", 100).andExpect(status().isOk()).andExpect(jsonPath("$.page.size").value(100));
        list(a, "size", 100, "page", 1_000_000).andExpect(status().isOk()).andExpect(jsonPath("$.content", empty()));

        expectProblem(list(a, "size", 101), 400, BookingQueryService.INVALID_SIZE);
        expectProblem(list(a, "size", 0), 400, BookingQueryService.INVALID_SIZE);
        expectProblem(list(a, "page", -1), 400, BookingQueryService.INVALID_PAGE);
        expectProblem(list(a, "page", Integer.MAX_VALUE), 400, BookingQueryService.INVALID_PAGE);
    }

    @ParameterizedTest
    @CsvSource({"from, 01.07.2026", "to, 2026-02-30", "status, DONE", "staffId, 42", "page, one", "size, 99999999999"})
    void aParameterOfTheWrongTypeIs400(String name, String value) throws Exception {
        list(a, name, value)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(content().string(not(containsString("java."))))
                .andExpect(content().string(not(containsString("com.clinicflow"))));
    }

    /** Every booking has its own staff member, service and customer, so no lookup can hit a cache. */
    @Test
    void theNumberOfQueriesDoesNotGrowWithTheNumberOfBookings() throws Exception {
        for (int i = 0; i < 6; i++) {
            String service = createService(mockMvc, a, "Service " + i, 45);
            String staff = createStaff(mockMvc, a, "Staff " + i, today.getDayOfWeek(), "09:00", "17:00", service);
            UUID customer = insertCustomer(a, "Customer " + i, "customer" + i + "@example.com", null);
            insertBooking(a, staff, service, customer, at(today, "09:00"), "CONFIRMED");
        }

        // Fewer than all six, so that both requests also need the count query.
        assertThat(queriesFor(1)).isEqualTo(queriesFor(5)).isPositive();
    }

    private long queriesFor(int size) throws Exception {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        statistics.setStatisticsEnabled(true);
        try {
            statistics.clear();
            list(a, "size", size).andExpect(jsonPath("$.content.length()").value(size));
            return statistics.getPrepareStatementCount();
        } finally {
            statistics.setStatisticsEnabled(false);
        }
    }

    // --- access -------------------------------------------------------------------------------

    @Test
    void anotherBusinessNeverSeesTheBookings() throws Exception {
        String massage = createService(mockMvc, b, "Massage", 45);
        String bea = createStaff(mockMvc, b, "Bea", today.getDayOfWeek(), "09:00", "17:00", massage);
        UUID customerOfB = insertCustomer(b, "Maya", "maya@example.com", null);
        String ofA = insertBooking(at(today, "09:00"));
        String ofB = insertBooking(b, bea, massage, customerOfB, at(today, "09:00"), "CONFIRMED");

        expectIds(list(a), ofA);
        expectIds(list(b), ofB);
        // The other business's staff id finds nothing, like an unknown one.
        expectIds(list(a, "staffId", bea));
        // A tenant id in the request is ignored.
        expectIds(list(a, "tenantId", b.tenantId()), ofA);

        detail(b, ofB).andExpect(status().isOk());
        expectProblem(detail(a, ofB), 404, BookingQueryService.NOT_FOUND);
        expectProblem(detail(b, ofA), 404, BookingQueryService.NOT_FOUND);
    }

    @Test
    void anUnknownBookingIs404AndAMalformedIdIs400() throws Exception {
        expectProblem(detail(a, UUID.randomUUID()), 404, BookingQueryService.NOT_FOUND);
        detail(a, "42").andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/bookings", "/api/bookings/7a4c1d5e-0000-4000-8000-000000000000"})
    void withoutATokenItIs401(String path) throws Exception {
        mockMvc.perform(get(path))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }
}
