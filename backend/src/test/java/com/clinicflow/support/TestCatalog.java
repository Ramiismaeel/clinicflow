package com.clinicflow.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.DayOfWeek;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.clinicflow.support.TestAccounts.Owner;
import com.jayway.jsonpath.JsonPath;

/** Sets up services and staff through the real owner API. */
public final class TestCatalog {

    private TestCatalog() {
    }

    /** @return the new service's id */
    public static String createService(MockMvc mockMvc, Owner owner, String name, int minutes) throws Exception {
        return create(mockMvc, owner, "/api/services",
                "{\"name\": \"%s\", \"durationMinutes\": %d}".formatted(name, minutes));
    }

    /**
     * A staff member who offers {@code serviceIds} and works from {@code start} to {@code end} on one
     * weekday only.
     *
     * @return the new staff member's id
     */
    public static String createStaff(MockMvc mockMvc, Owner owner, String name, DayOfWeek day,
                                     String start, String end, String... serviceIds) throws Exception {
        String id = create(mockMvc, owner, "/api/staff", "{\"name\": \"%s\"}".formatted(name));
        replace(mockMvc, owner, "/api/staff/" + id + "/services", "{\"serviceIds\": [%s]}".formatted(
                serviceIds.length == 0 ? "" : '"' + String.join("\", \"", serviceIds) + '"'));
        replace(mockMvc, owner, "/api/staff/" + id + "/working-hours", """
                {"windows": [{"dayOfWeek": %d, "start": "%s", "end": "%s"}]}"""
                .formatted(day.getValue(), start, end));
        return id;
    }

    private static String create(MockMvc mockMvc, Owner owner, String path, String json) throws Exception {
        String body = mockMvc.perform(post(path)
                        .header(HttpHeaders.AUTHORIZATION, owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.id");
    }

    private static void replace(MockMvc mockMvc, Owner owner, String path, String json) throws Exception {
        mockMvc.perform(put(path)
                        .header(HttpHeaders.AUTHORIZATION, owner.bearer())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk());
    }
}
