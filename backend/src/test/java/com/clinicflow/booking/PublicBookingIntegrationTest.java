package com.clinicflow.booking;

import static com.clinicflow.support.TestAccounts.registerTwoTenants;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

import com.clinicflow.service.ServiceOfferingService;
import com.clinicflow.staff.StaffMemberService;
import com.clinicflow.support.IntegrationTest;
import com.clinicflow.support.TestAccounts.Owner;
import com.clinicflow.support.TestAccounts.TwoTenants;
import com.jayway.jsonpath.JsonPath;

/**
 * Uses the real clock, so bookings are a week ahead: far from the notice and horizon limits, whose
 * exact edges {@link SlotCalculatorTest} covers with a fixed clock. Both businesses are in
 * Europe/Berlin. Anna (business A) works 09:00-17:00 on {@link #day} only and offers the
 * 45-minute haircut.
 */
class PublicBookingIntegrationTest extends IntegrationTest {

    private static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");
    private static final String MAYA = customer("Maya", "maya@example.com", "+49 30 1234");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private TransactionTemplate transactionTemplate;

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
        haircut = createService(a, "Haircut", 45);
        anna = createStaff(a, "Anna", "09:00", "17:00", haircut);
    }

    // --- helpers ------------------------------------------------------------------------------

    private String createService(Owner owner, String name, int minutes) throws Exception {
        return createdId(post("/api/services"), owner,
                "{\"name\": \"%s\", \"durationMinutes\": %d}".formatted(name, minutes));
    }

    /** Works on the weekday of {@link #day} only. */
    private String createStaff(Owner owner, String name, String start, String end, String... serviceIds)
            throws Exception {
        String id = createdId(post("/api/staff"), owner, "{\"name\": \"%s\"}".formatted(name));
        ownerPut(owner, "/api/staff/" + id + "/services", "{\"serviceIds\": [%s]}".formatted(
                serviceIds.length == 0 ? "" : '"' + String.join("\", \"", serviceIds) + '"'));
        ownerPut(owner, "/api/staff/" + id + "/working-hours", """
                {"windows": [{"dayOfWeek": %d, "start": "%s", "end": "%s"}]}"""
                .formatted(day.getDayOfWeek().getValue(), start, end));
        return id;
    }

    private String createdId(MockHttpServletRequestBuilder request, Owner owner, String json) throws Exception {
        String body = mockMvc.perform(request
                        .header(HttpHeaders.AUTHORIZATION, owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private void ownerPut(Owner owner, String path, String json) throws Exception {
        mockMvc.perform(put(path)
                        .header(HttpHeaders.AUTHORIZATION, owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk());
    }

    private static String customer(String name, String email, String phone) {
        return """
                {"name": "%s", "email": "%s", "phone": %s}"""
                .formatted(name, email, phone == null ? "null" : '"' + phone + '"');
    }

    /** {@code time} on {@link #day}, with Berlin's offset, e.g. {@code 2027-01-12T10:00+01:00}. */
    private OffsetDateTime at(String time) {
        return day.atTime(LocalTime.parse(time)).atZone(BERLIN).toOffsetDateTime();
    }

    private ResultActions postBooking(String slug, String json) throws Exception {
        return mockMvc.perform(post("/api/public/{slug}/bookings", slug)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private ResultActions book(Owner business, String serviceId, String staffId, Object startAt, String customer)
            throws Exception {
        return postBooking(business.slug(), """
                {"serviceId": "%s", "staffId": "%s", "startAt": "%s", "customer": %s}"""
                .formatted(serviceId, staffId, startAt, customer));
    }

    private ResultActions bookAnna(Object startAt) throws Exception {
        return book(a, haircut, anna, startAt, MAYA);
    }

    private static void expectProblem(ResultActions result, int status, String detail) throws Exception {
        result.andExpect(status().is(status))
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(detail));
    }

    private static void expectFieldErrors(ResultActions result, String... fields) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder(fields)));
    }

    /** Counted without the tenant filter. */
    private int count(String table) {
        return jdbc.queryForObject("select count(*) from " + table, Integer.class);
    }

    private void expectNothingStored() {
        assertThat(count("booking")).isZero();
        assertThat(count("customer")).isZero();
    }

    // --- happy path ---------------------------------------------------------------------------

    @Test
    void booksAFreeSlotAndReturnsOnlyThisBookingsDetails() throws Exception {
        bookAnna(at("10:00"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$.serviceName").value("Haircut"))
                .andExpect(jsonPath("$.staffName").value("Anna"))
                .andExpect(jsonPath("$.startAt").value(iso(at("10:00"))))
                .andExpect(jsonPath("$.endAt").value(iso(at("10:45"))))
                .andExpect(jsonPath("$.timezone").value("Europe/Berlin"))
                .andExpect(jsonPath("$.customerName").value("Maya"));

        var row = jdbc.queryForMap("""
                select b.tenant_id, b.staff_id, b.service_id, b.status, c.tenant_id as customer_tenant,
                       c.name, c.email, c.phone
                from booking b join customer c on c.id = b.customer_id""");
        assertThat(row)
                .containsEntry("tenant_id", a.tenantId())
                .containsEntry("customer_tenant", a.tenantId())
                .containsEntry("staff_id", UUID.fromString(anna))
                .containsEntry("service_id", UUID.fromString(haircut))
                .containsEntry("status", "CONFIRMED")
                .containsEntry("name", "Maya")
                .containsEntry("email", "maya@example.com")
                .containsEntry("phone", "+49 30 1234");
        assertThat(storedStart().toInstant()).isEqualTo(at("10:00").toInstant());
    }

    private static String iso(OffsetDateTime time) {
        return DateTimeFormatter.ISO_OFFSET_DATE_TIME.format(time);
    }

    private OffsetDateTime storedStart() {
        return jdbc.queryForObject("select start_at from booking", OffsetDateTime.class);
    }

    @Test
    void anyOffsetIsAcceptedAndTheAnswerIsInBusinessTime() throws Exception {
        OffsetDateTime inTokyo = at("10:00").withOffsetSameInstant(ZoneOffset.ofHours(9));

        bookAnna(inTokyo)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.startAt").value(iso(at("10:00"))));

        assertThat(storedStart().toInstant()).isEqualTo(at("10:00").toInstant());
    }

    @Test
    void theWeekdayIsTheBusinesssNotUtc() throws Exception {
        // 00:15 in Berlin is still the day before in UTC, when Nora does not work.
        String nora = createStaff(a, "Nora", "00:00", "02:00", haircut);

        book(a, haircut, nora, at("00:15").withOffsetSameInstant(ZoneOffset.UTC), MAYA)
                .andExpect(status().isCreated());
    }

    @Test
    void endStatusAndTenantFromTheBodyAreIgnored() throws Exception {
        postBooking(a.slug(), """
                {"serviceId": "%s", "staffId": "%s", "startAt": "%s", "customer": %s,
                 "endAt": "%s", "status": "CANCELLED", "tenantId": "%s"}"""
                .formatted(haircut, anna, at("10:00"), MAYA, at("10:15"), b.tenantId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.endAt").value(iso(at("10:45"))));

        assertThat(jdbc.queryForObject("select status from booking", String.class)).isEqualTo("CONFIRMED");
        assertThat(jdbc.queryForObject("select tenant_id from booking", UUID.class)).isEqualTo(a.tenantId());
        assertThat(jdbc.queryForObject("select end_at from booking", OffsetDateTime.class).toInstant())
                .isEqualTo(at("10:45").toInstant());
    }

    // --- slot rules ---------------------------------------------------------------------------

    @ParameterizedTest
    @CsvSource({
            "10:10, off the 15-minute grid",
            "08:45, before opening",
            "16:30, would end after closing"})
    void aTimeThatIsNoSlotIs422(String time, String reason) throws Exception {
        expectProblem(bookAnna(at(time)), 422, BookingService.SLOT_NOT_BOOKABLE);
        expectNothingStored();
    }

    @ParameterizedTest
    @CsvSource({
            "1, does not work that weekday",
            "-14, in the past",
            "35, beyond the 30-day horizon"})
    void aDayThatIsNotBookableIs422(int daysLater, String reason) throws Exception {
        OffsetDateTime start = day.plusDays(daysLater).atTime(10, 0).atZone(BERLIN).toOffsetDateTime();

        expectProblem(bookAnna(start), 422, BookingService.SLOT_NOT_BOOKABLE);
        expectNothingStored();
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "+999999999-12-31T23:59:59Z", "+999999999-12-31T23:59:59-18:00", "-999999999-01-01T00:00:00+18:00"})
    void anAbsurdDateIsAClientErrorNotA500(String startAt) throws Exception {
        bookAnna(startAt).andExpect(status().is4xxClientError());
        expectNothingStored();
    }

    @ParameterizedTest
    @ValueSource(strings = {"09:30", "10:00", "10:30"})
    void overlappingAnExistingBookingIs409(String time) throws Exception {
        bookAnna(at("10:00")).andExpect(status().isCreated());

        expectProblem(book(a, haircut, anna, at(time), customer("Liam", "liam@example.com", null)),
                409, BookingService.SLOT_TAKEN);

        assertThat(count("booking")).isEqualTo(1);
        assertThat(count("customer")).as("the rejected guest is not stored").isEqualTo(1);
    }

    @Test
    void backToBackBookingsAreAllowed() throws Exception {
        bookAnna(at("10:00")).andExpect(status().isCreated());

        bookAnna(at("09:15")).andExpect(status().isCreated());
        bookAnna(at("10:45")).andExpect(status().isCreated());
    }

    @Test
    void aCancelledBookingDoesNotBlockTheSlot() throws Exception {
        bookAnna(at("10:00")).andExpect(status().isCreated());
        jdbc.update("update booking set status = 'CANCELLED'");

        bookAnna(at("10:00")).andExpect(status().isCreated());
    }

    @Test
    void anotherStaffMemberCanBeBookedAtTheSameTime() throws Exception {
        String chris = createStaff(a, "Chris", "09:00", "17:00", haircut);
        bookAnna(at("10:00")).andExpect(status().isCreated());

        book(a, haircut, chris, at("10:00"), MAYA).andExpect(status().isCreated());
    }

    // --- double booking: the exclusion constraint (ADR-002) -------------------------------------

    /** Real threads and real commits. Several rounds, because the interleaving differs each time. */
    @Test
    void ofManySimultaneousRequestsForOneSlotExactlyOneWins() throws Exception {
        // A deadlock costs each loser up to a second (deadlock_timeout), so keep the numbers small.
        int threads = 5;
        List<String> slots = List.of("09:00", "10:00", "11:00", "12:00");
        List<Integer> oneWinner = new ArrayList<>(Collections.nCopies(threads - 1, 409));
        oneWinner.add(201);
        CyclicBarrier barrier = new CyclicBarrier(threads);

        try (ExecutorService executor = Executors.newFixedThreadPool(threads)) {
            for (String slot : slots) {
                List<Future<Integer>> results = new ArrayList<>();
                for (int i = 0; i < threads; i++) {
                    // Different guests, so the requests compete for the slot and not for a customer row.
                    String guest = customer("Guest", "guest%d@example.com".formatted(i), null);
                    results.add(executor.submit(() -> {
                        barrier.await();
                        return book(a, haircut, anna, at(slot), guest).andReturn().getResponse().getStatus();
                    }));
                }
                List<Integer> statuses = new ArrayList<>();
                for (Future<Integer> result : results) {
                    statuses.add(result.get(30, TimeUnit.SECONDS));
                }
                assertThat(statuses).as("slot %s", slot).containsExactlyInAnyOrderElementsOf(oneWinner);
            }
        }

        assertThat(jdbc.queryForObject("select count(*) from booking where status = 'CONFIRMED'", Integer.class))
                .isEqualTo(slots.size());
    }

    @Test
    void losingToABookingCommittedAfterTheCheckIs409() throws Exception {
        UUID customer = insertCustomer(a);

        Future<MockHttpServletResponse> request = whileInTransaction(
                () -> insertBooking(anna, customer, "10:30", "11:00", "CONFIRMED"),
                () -> { });

        expectSlotTaken(request);
        assertThat(count("booking")).isEqualTo(1);
    }

    @Test
    void theSlotIsBookedIfTheOtherBookingRollsBack() throws Exception {
        UUID customer = insertCustomer(a);

        Future<MockHttpServletResponse> request = transactionTemplate.execute(tx -> {
            tx.setRollbackOnly();
            return whileInTransaction(
                    () -> insertBooking(anna, customer, "10:30", "11:00", "CONFIRMED"),
                    () -> { });
        });

        assertThat(request.get(10, TimeUnit.SECONDS).getStatus()).isEqualTo(201);
        assertThat(count("booking")).isEqualTo(1);
    }

    /**
     * The request (10:00-10:45) waits for this transaction's first row, and the second row then
     * waits for the request. The request has waited longer, so PostgreSQL aborts that one.
     */
    @Test
    void losingThroughADeadlockIs409() throws Exception {
        UUID customer = insertCustomer(a);

        Future<MockHttpServletResponse> request = whileInTransaction(
                () -> insertBooking(anna, customer, "10:00", "10:15", "CONFIRMED"),
                () -> insertBooking(anna, customer, "10:30", "10:45", "CONFIRMED"));

        expectSlotTaken(request);
        assertThat(count("booking")).isEqualTo(2);
    }

    /**
     * Runs {@code first}, starts a booking request for 10:00, waits until that request is blocked by
     * this transaction, runs {@code second} and commits.
     */
    private Future<MockHttpServletResponse> whileInTransaction(Runnable first, Runnable second) {
        return transactionTemplate.execute(tx -> {
            first.run();
            FutureTask<MockHttpServletResponse> request =
                    new FutureTask<>(() -> bookAnna(at("10:00")).andReturn().getResponse());
            Thread.ofPlatform().daemon().start(request);
            // Same thread: the query needs this transaction's connection.
            await().pollInSameThread().until(this::anotherTransactionWaitsForThisOne);
            second.run();
            return request;
        });
    }

    private static void expectSlotTaken(Future<MockHttpServletResponse> request) throws Exception {
        MockHttpServletResponse response = request.get(10, TimeUnit.SECONDS);
        assertThat(response.getStatus()).isEqualTo(409);
        assertThat(response.getContentType()).isEqualTo(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        assertThat(JsonPath.<String>read(response.getContentAsString(), "$.detail"))
                .isEqualTo(BookingService.SLOT_TAKEN);
    }

    @ParameterizedTest
    @CsvSource({"10:00, 10:45", "09:30, 10:15", "10:30, 11:15", "10:15, 10:30", "09:00, 12:00"})
    void databaseRejectsAnOverlappingConfirmedBooking(String start, String end) throws Exception {
        UUID customer = insertCustomer(a);
        insertBooking(anna, customer, "10:00", "10:45", "CONFIRMED");

        assertThatThrownBy(() -> insertBooking(anna, customer, start, end, "CONFIRMED"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ex_booking_staff_overlap");
    }

    @Test
    void databaseAllowsBackToBackCancelledAndOtherStaffsBookings() throws Exception {
        String chris = createStaff(a, "Chris", "09:00", "17:00", haircut);
        UUID customer = insertCustomer(a);
        insertBooking(anna, customer, "10:00", "10:30", "CONFIRMED");

        insertBooking(anna, customer, "10:30", "11:00", "CONFIRMED");
        insertBooking(anna, customer, "10:00", "10:30", "CANCELLED");
        insertBooking(chris, customer, "10:00", "10:30", "CONFIRMED");

        // A cancelled booking cannot come back once its time is taken.
        assertThatThrownBy(() -> jdbc.update("update booking set status = 'CONFIRMED' where status = 'CANCELLED'"))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("ex_booking_staff_overlap");
    }

    /** Straight into business A's table, past every check in Java. */
    private void insertBooking(String staffId, UUID customerId, String start, String end, String status) {
        jdbc.update("""
                        insert into booking (id, tenant_id, staff_id, service_id, customer_id, start_at, end_at, status)
                        values (?, ?, ?::uuid, ?::uuid, ?, ?, ?, ?)""",
                UUID.randomUUID(), a.tenantId(), staffId, haircut, customerId, at(start), at(end), status);
    }

    // --- service and staff --------------------------------------------------------------------

    @Test
    void staffWhoDoesNotOfferTheServiceIs422() throws Exception {
        String massage = createService(a, "Massage", 30);

        expectProblem(book(a, massage, anna, at("10:00"), MAYA), 422, BookingService.SERVICE_NOT_OFFERED);
        expectNothingStored();
    }

    @Test
    void inactiveStaffIs404() throws Exception {
        jdbc.update("update staff_member set active = false where id = ?::uuid", anna);

        expectProblem(bookAnna(at("10:00")), 404, StaffMemberService.NOT_FOUND);
        expectNothingStored();
    }

    @Test
    void inactiveServiceIs404() throws Exception {
        jdbc.update("update service set active = false where id = ?::uuid", haircut);

        expectProblem(bookAnna(at("10:00")), 404, ServiceOfferingService.NOT_FOUND);
        expectNothingStored();
    }

    @Test
    void unknownIdsAndSlugAre404() throws Exception {
        String unknown = UUID.randomUUID().toString();

        expectProblem(book(a, unknown, anna, at("10:00"), MAYA), 404, ServiceOfferingService.NOT_FOUND);
        expectProblem(book(a, haircut, unknown, at("10:00"), MAYA), 404, StaffMemberService.NOT_FOUND);
        postBooking("no-such-business", "{}").andExpect(status().isNotFound());
        expectNothingStored();
    }

    // --- customer -----------------------------------------------------------------------------

    @Test
    void returningCustomerReusesTheRowAndKeepsTheStoredDetails() throws Exception {
        bookAnna(at("10:00")).andExpect(status().isCreated());

        // The answer must not reveal the stored name: anyone can type in someone else's email.
        book(a, haircut, anna, at("11:00"), customer("Someone Else", "  MAYA@Example.com ", "999"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerName").value("Someone Else"));

        assertThat(count("booking")).isEqualTo(2);
        assertThat(jdbc.queryForObject("select count(distinct customer_id) from booking", Integer.class)).isEqualTo(1);
        assertThat(jdbc.queryForList("select name || '|' || email || '|' || phone from customer", String.class))
                .containsExactly("Maya|maya@example.com|+49 30 1234");
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "\"  \""})
    void phoneIsOptional(String phone) throws Exception {
        book(a, haircut, anna, at("10:00"),
                "{\"name\": \" Maya \", \"email\": \"maya@example.com\", \"phone\": %s}".formatted(phone))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customerName").value("Maya"));

        assertThat(jdbc.queryForObject("select phone from customer", String.class)).isNull();
    }

    /**
     * Another transaction has inserted the same new email but not committed yet. The booking must
     * wait for it and reuse its row; "find, then insert" would fail on the unique key instead.
     */
    @Test
    void aCustomerBeingCreatedByAnotherRequestIsReused() throws Exception {
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            Future<Integer> booking = transactionTemplate.execute(tx -> {
                insertCustomer(a);
                Future<Integer> started = executor.submit(
                        () -> bookAnna(at("10:00")).andReturn().getResponse().getStatus());
                // Same thread: the query needs this transaction's connection.
                await().pollInSameThread().until(this::anotherTransactionWaitsForThisOne);
                return started;
            });
            assertThat(booking.get(10, TimeUnit.SECONDS)).isEqualTo(201);
        }

        assertThat(count("booking")).isEqualTo(1);
        assertThat(count("customer")).isEqualTo(1);
    }

    private boolean anotherTransactionWaitsForThisOne() {
        return jdbc.queryForObject("""
                select exists (select 1 from pg_locks
                               where not granted and transactionid = pg_current_xact_id()::xid)""", Boolean.class);
    }

    // --- validation ---------------------------------------------------------------------------

    @Test
    void missingFieldsAre400() throws Exception {
        expectFieldErrors(postBooking(a.slug(), "{}"), "serviceId", "staffId", "startAt", "customer");
        expectFieldErrors(book(a, haircut, anna, at("10:00"), "{}"), "customer.name", "customer.email");
    }

    @Test
    void invalidCustomerDetailsAre400() throws Exception {
        expectFieldErrors(book(a, haircut, anna, at("10:00"), customer("  ", "not-an-email", "1".repeat(31))),
                "customer.name", "customer.email", "customer.phone");
        expectFieldErrors(book(a, haircut, anna, at("10:00"), customer("x".repeat(101), "maya@example.com", null)),
                "customer.name");
        expectNothingStored();
    }

    @ParameterizedTest
    @ValueSource(strings = {"2027-01-12T10:00:00", "2027-01-12", "tomorrow"})
    void aStartWithoutAnOffsetIs400(String startAt) throws Exception {
        bookAnna(startAt)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    // --- tenant isolation ---------------------------------------------------------------------

    @Test
    void anotherBusinesssStaffOrServiceIs404() throws Exception {
        String serviceOfB = createService(b, "Haircut", 45);
        String staffOfB = createStaff(b, "Bea", "09:00", "17:00", serviceOfB);

        expectProblem(book(a, haircut, staffOfB, at("10:00"), MAYA), 404, StaffMemberService.NOT_FOUND);
        expectProblem(book(a, serviceOfB, anna, at("10:00"), MAYA), 404, ServiceOfferingService.NOT_FOUND);
        expectProblem(book(a, serviceOfB, staffOfB, at("10:00"), MAYA), 404, ServiceOfferingService.NOT_FOUND);
        expectNothingStored();
    }

    @Test
    void theSameEmailAtTwoBusinessesIsTwoCustomers() throws Exception {
        String serviceOfB = createService(b, "Haircut", 45);
        String staffOfB = createStaff(b, "Bea", "09:00", "17:00", serviceOfB);
        bookAnna(at("10:00")).andExpect(status().isCreated());

        book(b, serviceOfB, staffOfB, at("10:00"), customer("Maya B", "maya@example.com", null))
                .andExpect(status().isCreated());

        assertThat(jdbc.queryForObject("select name from customer where tenant_id = ?", String.class, a.tenantId()))
                .isEqualTo("Maya");
        assertThat(jdbc.queryForObject("select name from customer where tenant_id = ?", String.class, b.tenantId()))
                .isEqualTo("Maya B");
        assertThat(jdbc.queryForObject("""
                select count(*) from booking b join customer c on c.id = b.customer_id
                where b.tenant_id = c.tenant_id""", Integer.class)).isEqualTo(2);
    }

    /** Each row mixes one id of business A into a booking of business B. */
    @ParameterizedTest
    @ValueSource(strings = {"staff", "service", "customer"})
    void databaseRejectsABookingThatMixesTenants(String foreign) throws Exception {
        String serviceOfB = createService(b, "Haircut", 45);
        String staffOfB = createStaff(b, "Bea", "09:00", "17:00", serviceOfB);
        UUID customerOfA = insertCustomer(a);
        UUID customerOfB = insertCustomer(b);

        assertThatThrownBy(() -> jdbc.update("""
                        insert into booking (id, tenant_id, staff_id, service_id, customer_id, start_at, end_at, status)
                        values (?, ?, ?::uuid, ?::uuid, ?, now(), now() + interval '45 minutes', 'CONFIRMED')""",
                UUID.randomUUID(), b.tenantId(),
                foreign.equals("staff") ? anna : staffOfB,
                foreign.equals("service") ? haircut : serviceOfB,
                foreign.equals("customer") ? customerOfA : customerOfB))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("fk_booking_" + foreign);
    }

    private UUID insertCustomer(Owner business) {
        UUID id = UUID.randomUUID();
        jdbc.update("insert into customer (id, tenant_id, name, email) values (?, ?, 'Maya', 'maya@example.com')",
                id, business.tenantId());
        return id;
    }
}
