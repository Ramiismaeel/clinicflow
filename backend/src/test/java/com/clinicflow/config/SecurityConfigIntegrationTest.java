package com.clinicflow.config;

import static com.clinicflow.support.TestAccounts.tokenForUnknownUser;
import static com.clinicflow.support.TestData.uniqueSlug;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.test.web.servlet.MockMvc;

import com.clinicflow.support.IntegrationTest;

/** Which paths need a token. Login, register and /api/me have their own tests in the auth package. */
class SecurityConfigIntegrationTest extends IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Test
    void unknownApiPathWithoutTokenIs401NotA404() throws Exception {
        // Does not reveal which API paths exist.
        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"));
    }

    @Test
    void unknownApiPathWithTokenIs404() throws Exception {
        mockMvc.perform(get("/api/does-not-exist")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tokenForUnknownUser(jwtEncoder)))
                .andExpect(status().isNotFound())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void slugAvailabilityNeedsNoToken() throws Exception {
        mockMvc.perform(get("/api/slugs/availability").param("slug", uniqueSlug()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void publicEndpointIgnoresAnInvalidToken() throws Exception {
        mockMvc.perform(get("/api/slugs/availability").param("slug", uniqueSlug())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer garbage"))
                .andExpect(status().isOk());
    }

    @Test
    void unknownPublicApiPathIs404Not401() throws Exception {
        mockMvc.perform(get("/api/public/does-not-exist"))
                .andExpect(status().isNotFound());
    }

    @Test
    void spaRouteNeedsNoToken() throws Exception {
        mockMvc.perform(get("/app/bookings"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML));
    }
}
