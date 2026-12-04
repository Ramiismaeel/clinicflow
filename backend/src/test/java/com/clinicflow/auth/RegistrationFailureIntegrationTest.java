package com.clinicflow.auth;

import static com.clinicflow.support.TestData.registerJson;
import static com.clinicflow.support.TestData.uniqueEmail;
import static com.clinicflow.support.TestData.uniqueSlug;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.clinicflow.support.IntegrationTest;
import com.clinicflow.tenant.TenantRepository;
import com.clinicflow.tenant.TenantService;

/**
 * Failure paths that need spied repositories. Kept in its own class because the spies give it
 * a separate Spring context; all other integration tests share one cached context.
 */
class RegistrationFailureIntegrationTest extends IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoSpyBean
    private AppUserRepository appUserRepository;

    @MockitoSpyBean
    private TenantRepository tenantRepository;

    private ResultActions register(String json) throws Exception {
        return mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    @Test
    void failedOwnerInsertRollsBackTheTenant() throws Exception {
        // A plain RuntimeException, so the email-constraint translation cannot catch it.
        doThrow(new IllegalStateException("simulated failure"))
                .when(appUserRepository).saveAndFlush(any());
        String slug = uniqueSlug();

        register(registerJson(slug, uniqueEmail()))
                .andExpect(status().isInternalServerError());

        verify(tenantRepository).saveAndFlush(any());   // the tenant insert really happened
        assertThat(tenantRepository.existsBySlug(slug)).isFalse();
    }

    @Test
    void slugTakenBetweenCheckAndInsertIs409() throws Exception {
        String slug = uniqueSlug();
        register(registerJson(slug, uniqueEmail())).andExpect(status().isCreated());
        // Simulates a concurrent request: the pre-check passes, the unique constraint fires.
        doReturn(false).when(tenantRepository).existsBySlug(slug);
        String otherEmail = uniqueEmail();

        register(registerJson(slug, otherEmail))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(TenantService.SLUG_NOT_AVAILABLE));

        assertThat(appUserRepository.existsByEmail(otherEmail)).isFalse();
    }

    @Test
    void emailTakenBetweenCheckAndInsertIs409AndRollsBackTheTenant() throws Exception {
        String email = uniqueEmail();
        register(registerJson(uniqueSlug(), email)).andExpect(status().isCreated());
        doReturn(false).when(appUserRepository).existsByEmail(email);
        String otherSlug = uniqueSlug();

        register(registerJson(otherSlug, email))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(RegistrationService.EMAIL_TAKEN));

        verify(appUserRepository, atLeastOnce()).saveAndFlush(any());
        assertThat(tenantRepository.existsBySlug(otherSlug)).isFalse();
    }
}
