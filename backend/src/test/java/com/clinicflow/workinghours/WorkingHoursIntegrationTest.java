package com.clinicflow.workinghours;

import static com.clinicflow.support.TestAccounts.registerTwoTenants;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalTime;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.clinicflow.staff.StaffMemberService;
import com.clinicflow.support.IntegrationTest;
import com.clinicflow.support.TestAccounts.Owner;
import com.clinicflow.support.TestAccounts.TwoTenants;
import com.jayway.jsonpath.JsonPath;

class WorkingHoursIntegrationTest extends IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbc;

    private Owner a;
    private Owner b;

    @BeforeEach
    void registerTenants() throws Exception {
        TwoTenants tenants = registerTwoTenants(mockMvc);
        a = tenants.a();
        b = tenants.b();
    }

    // --- helpers ------------------------------------------------------------------------------

    private static String window(int day, String start, String end) {
        return """
                {"dayOfWeek": %d, "start": "%s", "end": "%s"}""".formatted(day, start, end);
    }

    private static String week(String... windows) {
        return Arrays.stream(windows).collect(Collectors.joining(", ", "{\"windows\": [", "]}"));
    }

    private String createStaff(Owner owner, String name) throws Exception {
        String body = mockMvc.perform(post("/api/staff")
                        .header(HttpHeaders.AUTHORIZATION, owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"%s\"}".formatted(name)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions getHours(Owner owner, String staffId) throws Exception {
        return mockMvc.perform(get("/api/staff/{id}/working-hours", staffId)
                .header(HttpHeaders.AUTHORIZATION, owner.bearer()));
    }

    private ResultActions putHours(Owner owner, String staffId, String json) throws Exception {
        return mockMvc.perform(put("/api/staff/{id}/working-hours", staffId)
                .header(HttpHeaders.AUTHORIZATION, owner.bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    /** The stored rows as "day start-end", in week order, read without the tenant filter. */
    private List<String> storedWindows(String staffId) {
        return jdbc.queryForList("""
                        select day_of_week || ' ' || to_char(start_time, 'HH24:MI')
                               || '-' || to_char(end_time, 'HH24:MI')
                        from working_hours where staff_id = ?::uuid order by day_of_week, start_time""",
                String.class, staffId);
    }

    private static void expectFieldErrors(ResultActions result, String... fields) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(fields.length))
                .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder(fields)));
    }

    // --- read and replace ---------------------------------------------------------------------

    @Test
    void newStaffMemberHasNoWorkingHours() throws Exception {
        String anna = createStaff(a, "Anna");

        getHours(a, anna)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.windows", empty()));
    }

    @Test
    void putStoresTheWeekAndReturnsItInWeekOrder() throws Exception {
        String anna = createStaff(a, "Anna");
        String json = week(
                window(3, "13:00", "17:00"),
                window(1, "09:00", "12:00"),
                window(3, "09:00", "12:00"),
                window(7, "10:00", "14:00"),
                window(1, "13:00", "17:30"));

        putHours(a, anna, json)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.windows[*].dayOfWeek", contains(1, 1, 3, 3, 7)))
                .andExpect(jsonPath("$.windows[*].start", contains("09:00", "13:00", "09:00", "13:00", "10:00")))
                .andExpect(jsonPath("$.windows[*].end", contains("12:00", "17:30", "12:00", "17:00", "14:00")));

        getHours(a, anna)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.windows[*].dayOfWeek", contains(1, 1, 3, 3, 7)))
                .andExpect(jsonPath("$.windows[*].start", contains("09:00", "13:00", "09:00", "13:00", "10:00")));
    }

    @Test
    void timesAreStoredAsTheGivenLocalTimesWithoutAnyTimezoneShift() throws Exception {
        String anna = createStaff(a, "Anna");

        putHours(a, anna, week(window(1, "00:00", "08:15"), window(5, "16:00", "23:45")))
                .andExpect(status().isOk());

        assertThat(storedWindows(anna)).containsExactly("1 00:00-08:15", "5 16:00-23:45");
        assertThat(jdbc.queryForObject("select tenant_id from working_hours where staff_id = ?::uuid limit 1",
                UUID.class, anna)).isEqualTo(a.tenantId());
    }

    @Test
    void putReplacesTheWholeWeekInsteadOfAdding() throws Exception {
        String anna = createStaff(a, "Anna");
        putHours(a, anna, week(window(1, "09:00", "12:00"), window(2, "09:00", "12:00")));

        putHours(a, anna, week(window(1, "09:00", "12:00"), window(4, "10:00", "18:00")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.windows[*].dayOfWeek", contains(1, 4)));

        assertThat(storedWindows(anna)).containsExactly("1 09:00-12:00", "4 10:00-18:00");
    }

    @Test
    void emptyListMeansTheStaffMemberDoesNotWork() throws Exception {
        String anna = createStaff(a, "Anna");
        putHours(a, anna, week(window(1, "09:00", "17:00")));

        putHours(a, anna, week())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.windows", empty()));
        assertThat(storedWindows(anna)).isEmpty();
    }

    @Test
    void windowsMayTouchAndTheSameTimesMayRepeatOnOtherDays() throws Exception {
        String anna = createStaff(a, "Anna");

        putHours(a, anna, week(
                        window(1, "09:00", "12:00"),
                        window(1, "12:00", "17:00"),
                        window(2, "09:00", "12:00")))
                .andExpect(status().isOk());
        assertThat(storedWindows(anna)).hasSize(3);
    }

    @Test
    void windowsOfOneStaffMemberDoNotAffectAnother() throws Exception {
        String anna = createStaff(a, "Anna");
        String chris = createStaff(a, "Chris");
        putHours(a, anna, week(window(1, "09:00", "17:00")));

        putHours(a, chris, week(window(1, "09:00", "17:00"))).andExpect(status().isOk());
        putHours(a, chris, week()).andExpect(status().isOk());

        assertThat(storedWindows(anna)).containsExactly("1 09:00-17:00");
    }

    @Test
    void unknownStaffMemberIs404() throws Exception {
        String unknown = UUID.randomUUID().toString();

        getHours(a, unknown)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(StaffMemberService.NOT_FOUND));
        putHours(a, unknown, week(window(1, "09:00", "17:00")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(StaffMemberService.NOT_FOUND));
    }

    @Test
    void endpointsNeedAToken() throws Exception {
        String anna = createStaff(a, "Anna");

        mockMvc.perform(get("/api/staff/{id}/working-hours", anna)).andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/staff/{id}/working-hours", anna)
                        .contentType(MediaType.APPLICATION_JSON).content(week()))
                .andExpect(status().isUnauthorized());
    }

    // --- validation ---------------------------------------------------------------------------

    @ParameterizedTest
    @CsvSource({"09:00, 09:00", "17:00, 09:00"})
    void endNotAfterStartIs400(String start, String end) throws Exception {
        String anna = createStaff(a, "Anna");

        expectFieldErrors(putHours(a, anna, week(window(1, start, end))), "windows[0].end");
    }

    @ParameterizedTest
    @CsvSource({
            "09:10, 12:00, windows[0].start",
            "09:00, 17:05, windows[0].end",
            "09:00, 12:59, windows[0].end"})
    void timeOffTheQuarterHourGridIs400(String start, String end, String field) throws Exception {
        String anna = createStaff(a, "Anna");

        expectFieldErrors(putHours(a, anna, week(window(1, start, end))), field);
    }

    @ParameterizedTest
    @ValueSource(strings = {"09:00:30", "9:00", "24:00", "nine"})
    void timeNotInHhMmFormatIs400(String start) throws Exception {
        String anna = createStaff(a, "Anna");

        putHours(a, anna, week(window(1, start, "17:00")))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 8, -1})
    void dayOutsideOneToSevenIs400(int day) throws Exception {
        String anna = createStaff(a, "Anna");

        expectFieldErrors(putHours(a, anna, week(window(day, "09:00", "17:00"))), "windows[0].dayOfWeek");
    }

    @Test
    void missingFieldsAre400() throws Exception {
        String anna = createStaff(a, "Anna");

        expectFieldErrors(putHours(a, anna, "{}"), "windows");
        expectFieldErrors(putHours(a, anna, "{\"windows\": [null]}"), "windows[0]");
        expectFieldErrors(putHours(a, anna, "{\"windows\": [{}]}"),
                "windows[0].dayOfWeek", "windows[0].start", "windows[0].end");
    }

    @Test
    void overlappingWindowsOnTheSameDayAre400AndChangeNothing() throws Exception {
        String anna = createStaff(a, "Anna");
        putHours(a, anna, week(window(1, "09:00", "17:00")));

        expectFieldErrors(putHours(a, anna, week(
                        window(1, "09:00", "12:00"),
                        window(2, "10:00", "11:00"),
                        window(1, "11:00", "13:00"))),
                "windows[2]");
        assertThat(storedWindows(anna)).containsExactly("1 09:00-17:00");
    }

    @Test
    void everyWindowInsideALongerOneIsReported() throws Exception {
        String anna = createStaff(a, "Anna");

        // 10-11 and 12-13 don't overlap each other, but both lie inside 09-17.
        expectFieldErrors(putHours(a, anna, week(
                        window(4, "12:00", "13:00"),
                        window(4, "09:00", "17:00"),
                        window(4, "10:00", "11:00"))),
                "windows[0]", "windows[2]");
    }

    @Test
    void duplicateWindowIs400() throws Exception {
        String anna = createStaff(a, "Anna");

        expectFieldErrors(putHours(a, anna, week(window(1, "09:00", "12:00"), window(1, "09:00", "12:00"))),
                "windows[1]");
    }

    @Test
    void atMost50Windows() throws Exception {
        String anna = createStaff(a, "Anna");
        // Non-overlapping: 15-minute windows spread over the week.
        List<String> all = IntStream.range(0, 51).mapToObj(i -> {
            LocalTime start = LocalTime.of(6, 0).plusMinutes(30L * (i / 7));
            return window(1 + i % 7, start.toString(), start.plusMinutes(15).toString());
        }).toList();

        putHours(a, anna, week(all.subList(0, 50).toArray(String[]::new))).andExpect(status().isOk());
        expectFieldErrors(putHours(a, anna, week(all.toArray(String[]::new))), "windows");
        assertThat(storedWindows(anna)).hasSize(50);
    }

    // --- tenant isolation ---------------------------------------------------------------------

    @Test
    void cannotReadAnotherBusinesssWorkingHours() throws Exception {
        String staffOfA = createStaff(a, "Anna");
        putHours(a, staffOfA, week(window(1, "09:00", "17:00")));

        getHours(b, staffOfA)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(StaffMemberService.NOT_FOUND))
                .andExpect(jsonPath("$.windows").doesNotExist());
    }

    @Test
    void cannotReplaceAnotherBusinesssWorkingHours() throws Exception {
        String staffOfA = createStaff(a, "Anna");
        putHours(a, staffOfA, week(window(1, "09:00", "17:00")));

        putHours(b, staffOfA, week(window(2, "10:00", "11:00")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(StaffMemberService.NOT_FOUND));
        putHours(b, staffOfA, week()).andExpect(status().isNotFound());

        assertThat(storedWindows(staffOfA)).containsExactly("1 09:00-17:00");
    }

    @Test
    void databaseRejectsAWindowForAnotherTenantsStaffMember() throws Exception {
        String staffOfA = createStaff(a, "Anna");

        assertThatThrownBy(() -> jdbc.update("""
                insert into working_hours (id, tenant_id, staff_id, day_of_week, start_time, end_time)
                values (?, ?, ?::uuid, 1, '09:00', '17:00')""", UUID.randomUUID(), b.tenantId(), staffOfA))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("fk_working_hours_staff");
    }

    @ParameterizedTest
    @CsvSource({
            "0, 09:00, 17:00, ck_working_hours_day",
            "1, 17:00, 09:00, ck_working_hours_order",
            "1, 09:10, 17:00, ck_working_hours_grid",
            "1, 09:00, 17:00:30, ck_working_hours_grid"})
    void databaseChecksRepeatTheApiRules(int day, String start, String end, String constraint) throws Exception {
        String anna = createStaff(a, "Anna");

        assertThatThrownBy(() -> jdbc.update("""
                insert into working_hours (id, tenant_id, staff_id, day_of_week, start_time, end_time)
                values (?, ?, ?::uuid, ?, ?::time, ?::time)""", UUID.randomUUID(), a.tenantId(), anna, day, start, end))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining(constraint);
    }
}
