package com.clinicflow.support;

import static com.clinicflow.support.TestData.PASSWORD;
import static com.clinicflow.support.TestData.registerJson;
import static com.clinicflow.support.TestData.uniqueEmail;
import static com.clinicflow.support.TestData.uniqueSlug;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.UUID;

import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

/** Registers owners through the real API and builds hand-made tokens for the failure cases. */
public final class TestAccounts {

    /** An owner created by {@link #registerOwner}, with the token returned by register. */
    public record Owner(UUID id, UUID tenantId, String email, String slug, String businessName, String accessToken) {

        public String bearer() {
            return "Bearer " + accessToken;
        }
    }

    /** Two separate businesses, for proving that one tenant cannot read or change the other's data. */
    public record TwoTenants(Owner a, Owner b) {
    }

    private TestAccounts() {
    }

    public static TwoTenants registerTwoTenants(MockMvc mockMvc) throws Exception {
        return new TwoTenants(registerOwner(mockMvc, "Business A"), registerOwner(mockMvc, "Business B"));
    }

    public static Owner registerOwner(MockMvc mockMvc, String businessName) throws Exception {
        String slug = uniqueSlug();
        String email = uniqueEmail();
        String body = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerJson(businessName, slug, "Europe/Berlin", email, PASSWORD)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return new Owner(
                UUID.fromString(JsonPath.read(body, "$.owner.id")),
                UUID.fromString(JsonPath.read(body, "$.tenant.id")),
                email, slug, businessName,
                JsonPath.read(body, "$.accessToken"));
    }

    /** A token with the same claims {@code SessionIssuer} sets, but with chosen times and ids. */
    public static String token(JwtEncoder encoder, UUID userId, UUID tenantId, Instant issuedAt, Instant expiresAt) {
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(userId.toString())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim("tenant_id", tenantId.toString())
                .claim("role", "OWNER")
                .build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue();
    }

    /** A valid token for a user that does not exist; enough for routing and access-rule tests. */
    public static String tokenForUnknownUser(JwtEncoder encoder) {
        Instant now = Instant.now();
        return token(encoder, UUID.randomUUID(), UUID.randomUUID(), now, now.plusSeconds(600));
    }
}
