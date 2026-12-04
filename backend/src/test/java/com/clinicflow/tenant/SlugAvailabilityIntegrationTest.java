package com.clinicflow.tenant;

import static com.clinicflow.support.TestData.uniqueSlug;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.clinicflow.support.IntegrationTest;

class SlugAvailabilityIntegrationTest extends IntegrationTest {

    private static final String URL = "/api/slugs/availability";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TenantService tenantService;

    @Test
    void unusedSlugIsAvailable() throws Exception {
        mockMvc.perform(get(URL).param("slug", uniqueSlug()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));
    }

    @Test
    void takenSlugIsNotAvailable() throws Exception {
        String slug = uniqueSlug();
        tenantService.create("Bloom Salon", slug, "Europe/Berlin");

        mockMvc.perform(get(URL).param("slug", slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
    }

    @ParameterizedTest
    @ValueSource(strings = {"app", "api", "admin", "login"})
    void reservedSlugIsNotAvailable(String slug) throws Exception {
        // Same answer as "taken": no hint which words are reserved.
        mockMvc.perform(get(URL).param("slug", slug))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false))
                .andExpect(jsonPath("$.reason").doesNotExist());
    }

    @ParameterizedTest
    @ValueSource(strings = {"Bloom-salon", "ab", "bloom--salon", " bloom-salon", "b"})
    void badFormatIs400WithErrors(String slug) throws Exception {
        mockMvc.perform(get(URL).param("slug", slug))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("slug"))
                .andExpect(jsonPath("$.errors[0].message")
                        .value("Use 3 to 50 lowercase letters, numbers and single hyphens."));
    }

    @Test
    void missingSlugIs400() throws Exception {
        mockMvc.perform(get(URL))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("slug"));
    }
}
