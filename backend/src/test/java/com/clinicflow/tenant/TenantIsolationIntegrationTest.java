package com.clinicflow.tenant;

import static com.clinicflow.support.TestAccounts.registerTwoTenants;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.clinicflow.support.IntegrationTest;
import com.clinicflow.support.TestAccounts.Owner;
import com.clinicflow.support.TestAccounts.TwoTenants;
import com.clinicflow.tenant.probe.TestNote;
import com.clinicflow.tenant.probe.TestNoteRepository;
import com.jayway.jsonpath.JsonPath;

/**
 * Proves the tenant filter (ADR-001) end to end with the test-only {@code test_note} table.
 * Every later tenant feature repeats the list and by-id checks for its own endpoints.
 */
class TenantIsolationIntegrationTest extends IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TestNoteRepository testNoteRepository;

    @Autowired
    private JwtEncoder jwtEncoder;

    private Owner a;
    private Owner b;

    @BeforeEach
    void registerTenants() throws Exception {
        TwoTenants tenants = registerTwoTenants(mockMvc);
        a = tenants.a();
        b = tenants.b();
    }

    private String createNote(String bearer, String json) throws Exception {
        String body = mockMvc.perform(post("/api/test-notes")
                        .header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private String createNote(Owner owner, String text) throws Exception {
        return createNote(owner.bearer(), """
                {"text": "%s"}
                """.formatted(text));
    }

    private ResultActions listNotes(String bearer) throws Exception {
        return mockMvc.perform(get("/api/test-notes").header(HttpHeaders.AUTHORIZATION, bearer));
    }

    // --- owner endpoints: tenant from the access token ----------------------------------------

    @Test
    void ownerListsOnlyTheirOwnRows() throws Exception {
        createNote(a, "note of A");
        createNote(b, "note of B");

        listNotes(a.bearer())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].text", contains("note of A")))
                .andExpect(jsonPath("$[*].tenantId", contains(a.tenantId().toString())));
        listNotes(b.bearer())
                .andExpect(jsonPath("$[*].text", contains("note of B")));
    }

    @Test
    void anotherTenantsRowByIdIs404() throws Exception {
        String noteOfB = createNote(b, "note of B");

        mockMvc.perform(get("/api/test-notes/{id}", noteOfB).header(HttpHeaders.AUTHORIZATION, a.bearer()))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
        mockMvc.perform(get("/api/test-notes/{id}", noteOfB).header(HttpHeaders.AUTHORIZATION, b.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("note of B"));
    }

    @Test
    void tenantIdInRequestBodyIsIgnored() throws Exception {
        String id = createNote(a.bearer(), """
                {"text": "smuggled", "tenantId": "%s", "tenant_id": "%s"}
                """.formatted(b.tenantId(), b.tenantId()));

        mockMvc.perform(get("/api/test-notes/{id}", id).header(HttpHeaders.AUTHORIZATION, a.bearer()))
                .andExpect(jsonPath("$.tenantId").value(a.tenantId().toString()));
        listNotes(b.bearer()).andExpect(jsonPath("$", empty()));
    }

    @Test
    void tokenWithoutTenantClaimSeesNoRows() throws Exception {
        createNote(a, "note of A");
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(a.id().toString())
                .issuedAt(now)
                .expiresAt(now.plusSeconds(600))
                .claim("role", "OWNER")
                .build();
        String noTenantToken = jwtEncoder
                .encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();

        listNotes("Bearer " + noTenantToken)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", empty()));
    }

    // --- public endpoints: tenant from the slug -----------------------------------------------

    @Test
    void publicEndpointUsesTheSlugsTenant() throws Exception {
        createNote(a, "note of A");
        createNote(b, "note of B");

        mockMvc.perform(get("/api/public/{slug}/test-notes", a.slug()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].text", contains("note of A")));
    }

    @Test
    void publicEndpointIgnoresAnotherTenantsToken() throws Exception {
        createNote(a, "note of A");
        createNote(b, "note of B");

        mockMvc.perform(get("/api/public/{slug}/test-notes", a.slug()).header(HttpHeaders.AUTHORIZATION, b.bearer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].text", contains("note of A")));
    }

    @Test
    void unknownSlugIs404() throws Exception {
        mockMvc.perform(get("/api/public/{slug}/test-notes", "no-such-business"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(TenantContextFilter.BUSINESS_NOT_FOUND));
    }

    // --- fail closed and no leaks between requests --------------------------------------------

    @Test
    void withoutTenantQueriesFindNothingAndInsertsFail() throws Exception {
        UUID noteOfA = UUID.fromString(createNote(a, "note of A"));

        // The test thread has no tenant: the same situation as a code path that forgot to set one.
        assertThat(TenantContext.current()).isEmpty();
        assertThat(testNoteRepository.findAll()).isEmpty();
        assertThat(testNoteRepository.findById(noteOfA)).isEmpty();
        assertThatThrownBy(() -> testNoteRepository.save(new TestNote("no tenant")))
                .satisfies(ex -> assertThat(NestedExceptionUtils.getMostSpecificCause(ex))
                        .isInstanceOf(IllegalStateException.class)
                        .hasMessageContaining("No tenant"));
    }

    @Test
    void tenantIsClearedAfterEveryRequest() throws Exception {
        // MockMvc runs the filters on the test thread, so a leaked ThreadLocal would show here.
        createNote(a, "note of A");
        assertThat(TenantContext.current()).isEmpty();

        mockMvc.perform(get("/api/public/{slug}/test-notes", b.slug()));
        assertThat(TenantContext.current()).isEmpty();

        mockMvc.perform(get("/api/test-notes/{id}", UUID.randomUUID()).header(HttpHeaders.AUTHORIZATION, a.bearer()))
                .andExpect(status().isNotFound());
        assertThat(TenantContext.current()).isEmpty();
    }
}
