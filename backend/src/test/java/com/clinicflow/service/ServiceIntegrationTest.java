package com.clinicflow.service;

import static com.clinicflow.support.TestAccounts.registerTwoTenants;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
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

class ServiceIntegrationTest extends IntegrationTest {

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

    /** JSON body; {@code null} values are sent as JSON null. */
    private static String serviceJson(String name, String description, Integer durationMinutes, Integer priceCents) {
        return """
                {"name": %s, "description": %s, "durationMinutes": %s, "priceCents": %s}
                """.formatted(quoted(name), quoted(description), durationMinutes, priceCents);
    }

    private static String quoted(String value) {
        return value == null ? "null" : '"' + value + '"';
    }

    private ResultActions create(Owner owner, String json) throws Exception {
        return mockMvc.perform(post("/api/services")
                .header(HttpHeaders.AUTHORIZATION, owner.bearer())
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    private String createService(Owner owner, String name) throws Exception {
        String body = create(owner, serviceJson(name, null, 30, 2500))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private ResultActions list(Owner owner) throws Exception {
        return mockMvc.perform(get("/api/services").header(HttpHeaders.AUTHORIZATION, owner.bearer()));
    }

    private ResultActions getById(Owner owner, String id) throws Exception {
        return mockMvc.perform(get("/api/services/{id}", id).header(HttpHeaders.AUTHORIZATION, owner.bearer()));
    }

    private static void expectFieldError(ResultActions result, String field) throws Exception {
        result.andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value(field));
    }

    // --- create -------------------------------------------------------------------------------

    @Test
    void createReturns201WithAnActiveService() throws Exception {
        create(a, serviceJson("Haircut", "Wash, cut and style", 45, 3500))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNotEmpty())
                .andExpect(jsonPath("$.name").value("Haircut"))
                .andExpect(jsonPath("$.description").value("Wash, cut and style"))
                .andExpect(jsonPath("$.durationMinutes").value(45))
                .andExpect(jsonPath("$.priceCents").value(3500))
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.tenantId").doesNotExist());
    }

    @Test
    void createStripsNameAndTreatsBlankDescriptionAsNone() throws Exception {
        create(a, serviceJson("  Haircut  ", "   ", 30, null))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Haircut"))
                .andExpect(jsonPath("$.description").isEmpty())
                .andExpect(jsonPath("$.priceCents").isEmpty());
    }

    @Test
    void createAcceptsBoundaryValues() throws Exception {
        create(a, serviceJson("n".repeat(100), "d".repeat(500), 15, 0)).andExpect(status().isCreated());
        create(a, serviceJson("Long treatment", null, 480, null)).andExpect(status().isCreated());
    }

    @Test
    void clientCannotSetTenantOrActiveFlag() throws Exception {
        String id = JsonPath.read(create(a, """
                        {"name": "Haircut", "durationMinutes": 30, "tenantId": "%s", "active": false}
                        """.formatted(b.tenantId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.active").value(true))
                .andReturn().getResponse().getContentAsString(), "$.id");

        UUID storedTenant = jdbc.queryForObject("select tenant_id from service where id = ?::uuid", UUID.class, id);
        assertThat(storedTenant).isEqualTo(a.tenantId());
        list(b).andExpect(jsonPath("$", empty()));
    }

    // --- validation (400) ---------------------------------------------------------------------

    @ParameterizedTest
    @ValueSource(ints = {0, -15, 10, 20, 50, 490, 495, 1440})
    void durationOutsideTheGridIs400(int minutes) throws Exception {
        ResultActions result = create(a, serviceJson("Haircut", null, minutes, null));
        expectFieldError(result, "durationMinutes");
        result.andExpect(jsonPath("$.errors[0].message").value("Use 15 to 480 minutes, in steps of 15."));
    }

    @Test
    void missingDurationIs400() throws Exception {
        expectFieldError(create(a, serviceJson("Haircut", null, null, null)), "durationMinutes");
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "   "})
    void blankNameIs400(String name) throws Exception {
        expectFieldError(create(a, serviceJson(name, null, 30, null)), "name");
    }

    @Test
    void missingNameIs400() throws Exception {
        expectFieldError(create(a, serviceJson(null, null, 30, null)), "name");
    }

    @Test
    void nameOver100CharactersIs400() throws Exception {
        expectFieldError(create(a, serviceJson("n".repeat(101), null, 30, null)), "name");
    }

    @Test
    void descriptionOver500CharactersIs400() throws Exception {
        expectFieldError(create(a, serviceJson("Haircut", "d".repeat(501), 30, null)), "description");
    }

    @Test
    void negativePriceIs400() throws Exception {
        expectFieldError(create(a, serviceJson("Haircut", null, 30, -1)), "priceCents");
    }

    // --- unique name per business (409) -------------------------------------------------------

    @Test
    void duplicateNameInTheSameBusinessIs409IgnoringCase() throws Exception {
        createService(a, "Haircut");

        create(a, serviceJson(" haircut ", null, 60, null))
                .andExpect(status().isConflict())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(ServiceOfferingService.NAME_TAKEN));
    }

    @Test
    void anotherBusinessMayUseTheSameName() throws Exception {
        createService(a, "Haircut");

        create(b, serviceJson("Haircut", null, 30, null)).andExpect(status().isCreated());
    }

    // --- list and get -------------------------------------------------------------------------

    @Test
    void listReturnsActiveAndInactiveServicesSortedByName() throws Exception {
        createService(a, "colour");
        createService(a, "Balayage");
        // Deactivation comes with CF-34; until then an inactive row is inserted directly.
        jdbc.update("""
                insert into service (id, tenant_id, name, duration_minutes, active)
                values (?, ?, 'beard trim', 30, false)""", UUID.randomUUID(), a.tenantId());

        list(a)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].name", contains("Balayage", "beard trim", "colour")))
                .andExpect(jsonPath("$[*].active", contains(true, false, true)));
    }

    @Test
    void getReturnsTheService() throws Exception {
        String id = createService(a, "Haircut");

        getById(a, id)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Haircut"))
                .andExpect(jsonPath("$.durationMinutes").value(30))
                .andExpect(jsonPath("$.priceCents").value(2500));
    }

    @Test
    void unknownIdIs404() throws Exception {
        getById(a, UUID.randomUUID().toString())
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(ServiceOfferingService.NOT_FOUND));
    }

    @Test
    void malformedIdIs400() throws Exception {
        getById(a, "not-a-uuid").andExpect(status().isBadRequest());
    }

    @Test
    void endpointsNeedAToken() throws Exception {
        mockMvc.perform(get("/api/services")).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(serviceJson("Haircut", null, 30, null)))
                .andExpect(status().isUnauthorized());
    }

    // --- tenant isolation ---------------------------------------------------------------------

    @Test
    void listNeverContainsAnotherBusinesssServices() throws Exception {
        createService(a, "Service of A");
        createService(b, "Service of B");

        list(a).andExpect(jsonPath("$[*].name", contains("Service of A")));
        list(b).andExpect(jsonPath("$[*].name", contains("Service of B")));
    }

    @Test
    void anotherBusinesssServiceByIdIs404NotForbidden() throws Exception {
        String serviceOfB = createService(b, "Service of B");

        getById(a, serviceOfB)
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value(ServiceOfferingService.NOT_FOUND));
        getById(b, serviceOfB).andExpect(status().isOk());
    }
}
