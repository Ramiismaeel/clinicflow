package com.clinicflow.config;

import com.clinicflow.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.forwardedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Uses the stand-in React build in src/test/resources/static (the real one is only copied in by the deploy workflow). */
class SpaConfigTest extends IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void root_forwardsToIndexHtml() throws Exception {
        // Spring Boot's welcome page; MockMvc doesn't follow forwards, so check the target instead.
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(forwardedUrl("index.html"));
    }

    @Test
    void indexHtml_isServed() throws Exception {
        mockMvc.perform(get("/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("spa-test-index")));
    }

    @Test
    void existingFile_isServedAsIs() throws Exception {
        mockMvc.perform(get("/assets/app.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("spa-test-asset")));
    }

    @Test
    void ownerRoute_fallsBackToIndexHtml() throws Exception {
        mockMvc.perform(get("/app/anything"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("spa-test-index")));
    }

    @Test
    void publicBookingRoute_fallsBackToIndexHtml() throws Exception {
        mockMvc.perform(get("/b/bloom-salon"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("spa-test-index")));
    }

    @Test
    void missingAsset_isNotFoundInsteadOfIndexHtml() throws Exception {
        // e.g. a stale /assets/index-<old hash>.js after a deploy: must not be answered with HTML
        mockMvc.perform(get("/assets/missing.js"))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingFileInRoot_isNotFound() throws Exception {
        mockMvc.perform(get("/does-not-exist.png"))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownApiPath_isProblemJsonNotFound() throws Exception {
        mockMvc.perform(get("/api/does-not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @Test
    void bareApiPath_doesNotFallBack() throws Exception {
        mockMvc.perform(get("/api"))
                .andExpect(status().isNotFound());
    }

    @Test
    void unknownActuatorPath_staysNotFound() throws Exception {
        mockMvc.perform(get("/actuator/env"))
                .andExpect(status().isNotFound());
    }
}
