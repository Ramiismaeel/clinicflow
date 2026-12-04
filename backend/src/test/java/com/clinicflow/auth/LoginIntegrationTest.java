package com.clinicflow.auth;

import static com.clinicflow.support.TestAccounts.registerOwner;
import static com.clinicflow.support.TestData.PASSWORD;
import static com.clinicflow.support.TestData.loginJson;
import static com.clinicflow.support.TestData.uniqueEmail;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.clinicflow.support.IntegrationTest;
import com.clinicflow.support.TestAccounts.Owner;
import com.jayway.jsonpath.JsonPath;

class LoginIntegrationTest extends IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    private ResultActions login(String json) throws Exception {
        return mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    // --- success ------------------------------------------------------------------------------

    @Test
    void returnsAccessTokenThatWorksOnMe() throws Exception {
        Owner owner = registerOwner(mockMvc, "Bloom Salon");

        String body = login(loginJson(owner.email(), PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andReturn().getResponse().getContentAsString();

        mockMvc.perform(get("/api/me").header(HttpHeaders.AUTHORIZATION,
                        "Bearer " + JsonPath.read(body, "$.accessToken")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(owner.email()));
    }

    @Test
    void normalizesEmail() throws Exception {
        Owner owner = registerOwner(mockMvc, "Bloom Salon");

        login(loginJson("  " + owner.email().toUpperCase() + "  ", PASSWORD))
                .andExpect(status().isOk());
    }

    @Test
    void isStatelessWithoutSessionCookie() throws Exception {
        Owner owner = registerOwner(mockMvc, "Bloom Salon");

        login(loginJson(owner.email(), PASSWORD))
                .andExpect(status().isOk())
                .andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
    }

    @Test
    void staleTokenInHeaderIsIgnored() throws Exception {
        // The SPA may still send an expired token; login must not fail because of it.
        Owner owner = registerOwner(mockMvc, "Bloom Salon");

        mockMvc.perform(post("/api/auth/login")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer expired.or.garbage")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson(owner.email(), PASSWORD)))
                .andExpect(status().isOk());
    }

    // --- failure (401) ------------------------------------------------------------------------

    @Test
    void wrongPasswordIs401() throws Exception {
        Owner owner = registerOwner(mockMvc, "Bloom Salon");

        login(loginJson(owner.email(), "wrong-password"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value(LoginService.INVALID_CREDENTIALS))
                .andExpect(jsonPath("$.accessToken").doesNotExist());
    }

    @Test
    void unknownEmailGetsExactlyTheSameResponseAsWrongPassword() throws Exception {
        Owner owner = registerOwner(mockMvc, "Bloom Salon");

        String wrongPassword = login(loginJson(owner.email(), "wrong-password"))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();
        String unknownEmail = login(loginJson(uniqueEmail(), PASSWORD))
                .andExpect(status().isUnauthorized())
                .andReturn().getResponse().getContentAsString();

        assertThat(unknownEmail).isEqualTo(wrongPassword);
    }

    @Test
    void passwordOver72BytesIs401NotA500() throws Exception {
        Owner owner = registerOwner(mockMvc, "Bloom Salon");

        login(loginJson(owner.email(), "€".repeat(25)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value(LoginService.INVALID_CREDENTIALS));
    }

    // --- validation (400) ---------------------------------------------------------------------

    @Test
    void missingFieldsAre400() throws Exception {
        login("{}")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder("email", "password")));
    }
}
