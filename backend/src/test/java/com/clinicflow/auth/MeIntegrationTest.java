package com.clinicflow.auth;

import static com.clinicflow.support.TestAccounts.registerOwner;
import static com.clinicflow.support.TestAccounts.token;
import static com.clinicflow.support.TestAccounts.tokenForUnknownUser;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.clinicflow.support.IntegrationTest;
import com.clinicflow.support.TestAccounts.Owner;

class MeIntegrationTest extends IntegrationTest {

    private static final String UNAUTHORIZED_DETAIL = "Please log in to continue.";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private JwtDecoder jwtDecoder;

    private ResultActions me(String bearerToken) throws Exception {
        return mockMvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken));
    }

    private static void expectUnauthorized(ResultActions result) throws Exception {
        result.andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.detail").value(UNAUTHORIZED_DETAIL));
    }

    // --- valid token --------------------------------------------------------------------------

    @Test
    void registerTokenReturnsUserAndTenant() throws Exception {
        Owner owner = registerOwner(mockMvc, "Bloom Salon");

        me(owner.accessToken())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(owner.id().toString()))
                .andExpect(jsonPath("$.email").value(owner.email()))
                .andExpect(jsonPath("$.role").value("OWNER"))
                .andExpect(jsonPath("$.tenant.id").value(owner.tenantId().toString()))
                .andExpect(jsonPath("$.tenant.name").value("Bloom Salon"))
                .andExpect(jsonPath("$.tenant.slug").value(owner.slug()))
                .andExpect(jsonPath("$.tenant.timezone").value("Europe/Berlin"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void eachOwnerSeesOnlyTheirOwnBusiness() throws Exception {
        Owner a = registerOwner(mockMvc, "Business A");
        Owner b = registerOwner(mockMvc, "Business B");

        me(a.accessToken())
                .andExpect(jsonPath("$.email").value(a.email()))
                .andExpect(jsonPath("$.tenant.slug").value(a.slug()));
        me(b.accessToken())
                .andExpect(jsonPath("$.email").value(b.email()))
                .andExpect(jsonPath("$.tenant.slug").value(b.slug()));
    }

    @Test
    void tokenCarriesUserIdTenantIdAndRoleButNoEmail() throws Exception {
        Owner owner = registerOwner(mockMvc, "Bloom Salon");

        Jwt jwt = jwtDecoder.decode(owner.accessToken());

        assertThat(jwt.getSubject()).isEqualTo(owner.id().toString());
        assertThat(jwt.getClaimAsString(SessionIssuer.TENANT_ID_CLAIM)).isEqualTo(owner.tenantId().toString());
        assertThat(jwt.getClaimAsString(SessionIssuer.ROLE_CLAIM)).isEqualTo("OWNER");
        assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt())).isEqualTo(Duration.ofMinutes(15));
        assertThat(jwt.getHeaders()).containsEntry("alg", "HS256");
        assertThat(jwt.getClaims().values()).doesNotContain(owner.email());
    }

    // --- invalid token (401) ------------------------------------------------------------------

    @Test
    void missingTokenIs401() throws Exception {
        expectUnauthorized(mockMvc.perform(get("/api/me")));
    }

    @Test
    void expiredTokenIs401() throws Exception {
        Owner owner = registerOwner(mockMvc, "Bloom Salon");
        // More than the decoder's 60 s clock skew in the past.
        Instant now = Instant.now();
        String expired = token(jwtEncoder, owner.id(), owner.tenantId(),
                now.minus(Duration.ofMinutes(20)), now.minus(Duration.ofMinutes(5)));

        expectUnauthorized(me(expired));
    }

    @Test
    void tamperedTokenIs401() throws Exception {
        // Owner A's signature with a payload changed to owner B's id: an impersonation attempt.
        Owner a = registerOwner(mockMvc, "Business A");
        Owner b = registerOwner(mockMvc, "Business B");
        String[] parts = a.accessToken().split("\\.");
        String payload = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8)
                .replace(a.id().toString(), b.id().toString());
        String tampered = parts[0] + "."
                + Base64.getUrlEncoder().withoutPadding().encodeToString(payload.getBytes(StandardCharsets.UTF_8))
                + "." + parts[2];

        expectUnauthorized(me(tampered));
    }

    @Test
    void tokenSignedWithAnotherKeyIs401() throws Exception {
        Owner owner = registerOwner(mockMvc, "Bloom Salon");
        byte[] otherSecret = "another-secret-key-with-at-least-32-bytes".getBytes(StandardCharsets.UTF_8);
        JwtEncoder otherEncoder = NimbusJwtEncoder.withSecretKey(new SecretKeySpec(otherSecret, "HmacSHA256"))
                .algorithm(MacAlgorithm.HS256)
                .build();
        Instant now = Instant.now();

        expectUnauthorized(me(token(otherEncoder, owner.id(), owner.tenantId(), now, now.plusSeconds(600))));
    }

    @Test
    void unsignedAlgNoneTokenIs401() throws Exception {
        Owner owner = registerOwner(mockMvc, "Bloom Salon");
        Base64.Encoder base64 = Base64.getUrlEncoder().withoutPadding();
        long exp = Instant.now().plusSeconds(600).getEpochSecond();
        String header = base64.encodeToString("{\"alg\":\"none\"}".getBytes(StandardCharsets.UTF_8));
        String payload = base64.encodeToString("""
                {"sub":"%s","tenant_id":"%s","role":"OWNER","exp":%d}"""
                .formatted(owner.id(), owner.tenantId(), exp).getBytes(StandardCharsets.UTF_8));

        expectUnauthorized(me(header + "." + payload + "."));
    }

    @Test
    void malformedTokenIs401() throws Exception {
        expectUnauthorized(me("not-a-jwt"));
    }

    @Test
    void validTokenForDeletedOrUnknownUserIs401() throws Exception {
        me(tokenForUnknownUser(jwtEncoder))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(MeService.SESSION_INVALID));
    }
}
