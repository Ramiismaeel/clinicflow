package com.clinicflow.staff;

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

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.clinicflow.service.ServiceOfferingService;
import com.clinicflow.support.IntegrationTest;
import com.clinicflow.support.TestAccounts.Owner;
import com.clinicflow.support.TestAccounts.TwoTenants;
import com.jayway.jsonpath.JsonPath;

class StaffIntegrationTest extends IntegrationTest {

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

    private static String staffJson(String name, String title) {
        return """
                {"name": %s, "title": %s}
                """.formatted(quoted(name), quoted(title));
    }

    private static String quoted(String value) {
        return value == null ? "null" : '"' + value + '"';
    }

    private static String serviceIdsJson(String... ids) {
        return Arrays.stream(ids).map(StaffIntegrationTest::quoted)
                .collect(Collectors.joining(", ", "{\"serviceIds\": [", "]}"));
    }

    private ResultActions create(Owner owner, String json) throws Exception {
        return mockMvc.perform(post("/api/staff")
                .header(HttpHeaders.AUTHORIZATION, owner.bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private String createStaff(Owner owner, String name) throws Exception {
        return idOf(create(owner, staffJson(name, null)).andExpect(status().isCreated()));
    }

    private String createService(Owner owner, String name) throws Exception {
        return idOf(mockMvc.perform(post("/api/services")
                        .header(HttpHeaders.AUTHORIZATION, owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "%s", "durationMinutes": 30}
                                """.formatted(name)))
                .andExpect(status().isCreated()));
    }

    private static String idOf(ResultActions result) throws Exception {
        return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
    }

    private ResultActions list(Owner owner) throws Exception {
        return mockMvc.perform(get("/api/staff").header(HttpHeaders.AUTHORIZATION, owner.bearer()));
    }

    private ResultActions getById(Owner owner, String id) throws Exception {
        return mockMvc.perform(get("/api/staff/{id}", id).header(HttpHeaders.AUTHORIZATION, owner.bearer()));
    }

    private ResultActions assign(Owner owner, String staffId, String json) throws Exception {
        return mockMvc.perform(put("/api/staff/{id}/services", staffId)
                .header(HttpHeaders.AUTHORIZATION, owner.bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private List<UUID> storedServiceIds(String staffId) {
        return jdbc.queryForList("select service_id from staff_service where staff_id = ?::uuid",
                UUID.class, staffId);
    }

    private static void expectFieldError(ResultActions result, String field) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value(field));
    }

    // --- create -------------------------------------------------------------------------------

    @Test
    void createReturns201WithAnActiveStaffMemberWithoutServices() throws Exception {
        create(a, staffJson("Anna", "Senior stylist"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.name").value("Anna"))
                .andExpect(jsonPath("$.title").value("Senior stylist"))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.serviceIds", empty()))
                .andExpect(jsonPath("$.tenantId").doesNotExist());
    }

    @Test
    void createStripsNameAndTreatsBlankTitleAsNone() throws Exception {
        create(a, staffJson("  Anna  ", "   "))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Anna"))
                .andExpect(jsonPath("$.title").isEmpty());
    }

    @Test
    void twoStaffMembersMayShareAName() throws Exception {
        createStaff(a, "Anna");
        create(a, staffJson("Anna", "Junior stylist")).andExpect(status().isCreated());
    }

    @Test
    void clientCannotSetTenantOrActiveFlag() throws Exception {
        String id = idOf(create(a, """
                        {"name": "Anna", "tenantId": "%s", "active": false}
                        """.formatted(b.tenantId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.active").value(true)));

        assertThat(jdbc.queryForObject("select tenant_id from staff_member where id = ?::uuid", UUID.class, id))
                .isEqualTo(a.tenantId());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void blankNameIs400(String name) throws Exception {
        expectFieldError(create(a, staffJson(name, null)), "name");
    }

    @Test
    void missingNameIs400() throws Exception {
        expectFieldError(create(a, staffJson(null, null)), "name");
    }

    @Test
    void nameOrTitleOver100CharactersIs400() throws Exception {
        create(a, staffJson("n".repeat(100), "t".repeat(100))).andExpect(status().isCreated());
        expectFieldError(create(a, staffJson("n".repeat(101), null)), "name");
        expectFieldError(create(a, staffJson("Anna", "t".repeat(101))), "title");
    }

    // --- list and get -------------------------------------------------------------------------

    @Test
    void listReturnsActiveAndInactiveStaffSortedByNameWithTheirServices() throws Exception {
        String haircut = createService(a, "Haircut");
        String colour = createService(a, "Colour");
        String chris = createStaff(a, "chris");
        createStaff(a, "Anna");
        assign(a, chris, serviceIdsJson(haircut, colour)).andExpect(status().isOk());
        // Deactivation comes with CF-34; until then an inactive row is inserted directly.
        jdbc.update("""
                insert into staff_member (id, tenant_id, name, active)
                values (?, ?, 'Bea', false)""", UUID.randomUUID(), a.tenantId());

        list(a)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("Anna", "Bea", "chris")))
                .andExpect(jsonPath("$[*].active", contains(true, false, true)))
                .andExpect(jsonPath("$[0].serviceIds", empty()))
                .andExpect(jsonPath("$[2].serviceIds", containsInAnyOrder(haircut, colour)));
    }

    @Test
    void getIncludesAssignedServiceIds() throws Exception {
        String haircut = createService(a, "Haircut");
        String anna = createStaff(a, "Anna");
        assign(a, anna, serviceIdsJson(haircut));

        getById(a, anna)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Anna"))
                .andExpect(jsonPath("$.serviceIds", contains(haircut)));
    }

    @Test
    void unknownIdIs404() throws Exception {
        getById(a, UUID.randomUUID().toString())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(StaffMemberService.NOT_FOUND));
    }

    @Test
    void endpointsNeedAToken() throws Exception {
        mockMvc.perform(get("/api/staff")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/staff").contentType(MediaType.APPLICATION_JSON).content(staffJson("Anna", null)))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/staff/{id}/services", UUID.randomUUID())
                        .contentType(MediaType.APPLICATION_JSON).content(serviceIdsJson()))
                .andExpect(status().isUnauthorized());
    }

    // --- replace services ---------------------------------------------------------------------

    @Test
    void putReplacesTheWholeSet() throws Exception {
        String haircut = createService(a, "Haircut");
        String colour = createService(a, "Colour");
        String beard = createService(a, "Beard trim");
        String anna = createStaff(a, "Anna");

        assign(a, anna, serviceIdsJson(haircut, colour))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serviceIds", containsInAnyOrder(haircut, colour)));
        // Colour stays, haircut goes, beard trim is added.
        assign(a, anna, serviceIdsJson(colour, beard))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serviceIds", containsInAnyOrder(colour, beard)));

        assertThat(storedServiceIds(anna)).containsExactlyInAnyOrder(UUID.fromString(colour), UUID.fromString(beard));
    }

    @Test
    void putWithEmptyListRemovesAllServices() throws Exception {
        String haircut = createService(a, "Haircut");
        String anna = createStaff(a, "Anna");
        assign(a, anna, serviceIdsJson(haircut));

        assign(a, anna, serviceIdsJson())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serviceIds", empty()));
        assertThat(storedServiceIds(anna)).isEmpty();
    }

    @Test
    void putIsIdempotentAndIgnoresDuplicateIds() throws Exception {
        String haircut = createService(a, "Haircut");
        String anna = createStaff(a, "Anna");

        assign(a, anna, serviceIdsJson(haircut, haircut)).andExpect(status().isOk());
        assign(a, anna, serviceIdsJson(haircut))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serviceIds", contains(haircut)));
        assertThat(storedServiceIds(anna)).containsExactly(UUID.fromString(haircut));
    }

    @Test
    void putWithAnUnknownServiceIs404AndChangesNothing() throws Exception {
        String haircut = createService(a, "Haircut");
        String colour = createService(a, "Colour");
        String anna = createStaff(a, "Anna");
        assign(a, anna, serviceIdsJson(haircut));

        assign(a, anna, serviceIdsJson(colour, UUID.randomUUID().toString()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(ServiceOfferingService.NOT_FOUND));
        assertThat(storedServiceIds(anna)).containsExactly(UUID.fromString(haircut));
    }

    @Test
    void putWithoutServiceIdsIs400() throws Exception {
        String anna = createStaff(a, "Anna");

        expectFieldError(assign(a, anna, "{}"), "serviceIds");
        expectFieldError(assign(a, anna, "{\"serviceIds\": [null]}"), "serviceIds[0]");
        assign(a, anna, "{\"serviceIds\": [\"not-a-uuid\"]}").andExpect(status().isBadRequest());
    }

    // --- tenant isolation ---------------------------------------------------------------------

    @Test
    void listNeverContainsAnotherBusinesssStaff() throws Exception {
        createStaff(a, "Staff of A");
        createStaff(b, "Staff of B");

        list(a).andExpect(jsonPath("$[*].name", contains("Staff of A")));
        list(b).andExpect(jsonPath("$[*].name", contains("Staff of B")));
    }

    @Test
    void anotherBusinesssStaffMemberByIdIs404() throws Exception {
        String staffOfB = createStaff(b, "Staff of B");

        getById(a, staffOfB)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(StaffMemberService.NOT_FOUND));
        getById(b, staffOfB).andExpect(status().isOk());
    }

    @Test
    void cannotAssignServicesToAnotherBusinesssStaffMember() throws Exception {
        String serviceOfA = createService(a, "Haircut");
        String staffOfB = createStaff(b, "Staff of B");

        assign(a, staffOfB, serviceIdsJson(serviceOfA))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(StaffMemberService.NOT_FOUND));
        assertThat(storedServiceIds(staffOfB)).isEmpty();
    }

    @Test
    void cannotAssignAnotherBusinesssService() throws Exception {
        String serviceOfA = createService(a, "Haircut");
        String serviceOfB = createService(b, "Haircut");
        String anna = createStaff(a, "Anna");
        assign(a, anna, serviceIdsJson(serviceOfA));

        assign(a, anna, serviceIdsJson(serviceOfA, serviceOfB))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(ServiceOfferingService.NOT_FOUND));
        assertThat(storedServiceIds(anna)).containsExactly(UUID.fromString(serviceOfA));
    }

    @Test
    void databaseRejectsACrossTenantLinkEvenWithoutTheApi() throws Exception {
        String staffOfA = createStaff(a, "Anna");
        String serviceOfB = createService(b, "Haircut");
        String insert = "insert into staff_service (tenant_id, staff_id, service_id) values (?, ?::uuid, ?::uuid)";

        // Whichever tenant_id the row claims, one of the two composite foreign keys fails.
        assertThatThrownBy(() -> jdbc.update(insert, a.tenantId(), staffOfA, serviceOfB))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("fk_staff_service_service");
        assertThatThrownBy(() -> jdbc.update(insert, b.tenantId(), staffOfA, serviceOfB))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("fk_staff_service_staff");
    }
}
