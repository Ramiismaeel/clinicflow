package com.clinicflow.auth;

import static com.clinicflow.support.TestData.PASSWORD;
import static com.clinicflow.support.TestData.registerJson;
import static com.clinicflow.support.TestData.uniqueEmail;
import static com.clinicflow.support.TestData.uniqueSlug;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.clinicflow.support.IntegrationTest;
import com.clinicflow.tenant.TenantRepository;
import com.clinicflow.tenant.TenantService;

class RegistrationIntegrationTest extends IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TenantRepository tenantRepository;

    @Autowired
    private AppUserRepository appUserRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbc;

    private ResultActions register(String json) throws Exception {
        return mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json));
    }

    // --- happy path ---------------------------------------------------------------------------

    @Test
    void createsTenantAndOwnerAndReturns201() throws Exception {
        String slug = uniqueSlug();
        String email = uniqueEmail();

        register(registerJson("Bloom Salon", slug, "Europe/Berlin", email, PASSWORD))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tenant.id").isNotEmpty())
                .andExpect(jsonPath("$.tenant.name").value("Bloom Salon"))
                .andExpect(jsonPath("$.tenant.slug").value(slug))
                .andExpect(jsonPath("$.tenant.timezone").value("Europe/Berlin"))
                .andExpect(jsonPath("$.owner.id").isNotEmpty())
                .andExpect(jsonPath("$.owner.email").value(email))
                .andExpect(jsonPath("$.owner.role").value("OWNER"))
                // Logged in right after sign-up (CF-14); MeIntegrationTest checks the token works.
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(content().string(not(containsString("password"))))
                .andExpect(content().string(not(containsString("{bcrypt}"))));

        Map<String, Object> owner = jdbc.queryForMap("""
                select u.password_hash, u.role
                from app_user u join tenant t on t.id = u.tenant_id
                where t.slug = ? and u.email = ?""", slug, email);
        String hash = (String) owner.get("password_hash");
        assertThat(owner.get("role")).isEqualTo("OWNER");
        assertThat(hash).startsWith("{bcrypt}").doesNotContain(PASSWORD);
        assertThat(passwordEncoder.matches(PASSWORD, hash)).isTrue();
    }

    @Test
    void normalizesEmail() throws Exception {
        String email = uniqueEmail();
        String messy = "  " + email.toUpperCase() + "  ";

        register(registerJson(uniqueSlug(), messy))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.owner.email").value(email));

        assertThat(appUserRepository.existsByEmail(email)).isTrue();
    }

    @Test
    void roleInBodyIsIgnored() throws Exception {
        String email = uniqueEmail();
        String json = """
                {"businessName": "Bloom Salon", "slug": "%s", "timezone": "Europe/Berlin",
                 "email": "%s", "password": "%s", "role": "ADMIN"}
                """.formatted(uniqueSlug(), email, PASSWORD);

        register(json)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.owner.role").value("OWNER"));

        assertThat(jdbc.queryForObject("select role from app_user where email = ?", String.class, email))
                .isEqualTo("OWNER");
    }

    // --- validation (400) ---------------------------------------------------------------------

    @Test
    void missingFieldsAre400WithOneErrorEach() throws Exception {
        register("{}")
                .andExpect(status().isBadRequest())
                .andExpect(content().contentType(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors[*].field", containsInAnyOrder(
                        "businessName", "slug", "timezone", "email", "password")));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ab", "Bloom-salon", "bloom salon", "-bloom", "bloom-", "bloom--salon",
            "bloom_salon", " bloom-salon", "b"})
    void badSlugFormatIs400(String slug) throws Exception {
        String email = uniqueEmail();

        register(registerJson(slug, email))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("slug"));

        assertThat(appUserRepository.existsByEmail(email)).isFalse();
    }

    @Test
    void tooLongSlugIs400() throws Exception {
        register(registerJson(uniqueSlug() + "-abcdefghijkl", uniqueEmail()))   // 51 characters
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("slug"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"Mars/Olympus", "+02:00", "UTC+2", "europe/berlin", "CET+1"})
    void invalidTimezoneIs400(String timezone) throws Exception {
        register(registerJson("Bloom Salon", uniqueSlug(), timezone, uniqueEmail(), PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.length()").value(1))
                .andExpect(jsonPath("$.errors[0].field").value("timezone"));
    }

    @Test
    void invalidEmailIs400() throws Exception {
        register(registerJson(uniqueSlug(), "not-an-email"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("email"));
    }

    @Test
    void shortPasswordIs400() throws Exception {
        register(registerJson("Bloom Salon", uniqueSlug(), "Europe/Berlin", uniqueEmail(), "1234567"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("password"))
                .andExpect(jsonPath("$.errors[0].message").value("Use at least 8 characters."));
    }

    @Test
    void passwordOver72BytesIs400NotA500() throws Exception {
        register(registerJson("Bloom Salon", uniqueSlug(), "Europe/Berlin", uniqueEmail(), "€".repeat(25)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("password"));
    }

    @Test
    void blankBusinessNameIs400() throws Exception {
        register(registerJson("   ", uniqueSlug(), "Europe/Berlin", uniqueEmail(), PASSWORD))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("businessName"));
    }

    // --- conflicts (409) ----------------------------------------------------------------------

    @ParameterizedTest
    @ValueSource(strings = {"app", "api", "admin", "login"})
    void reservedSlugIs409LikeTaken(String slug) throws Exception {
        register(registerJson(slug, uniqueEmail()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(TenantService.SLUG_NOT_AVAILABLE))
                .andExpect(jsonPath("$.errors").doesNotExist());
    }

    @Test
    void takenSlugIs409AndOtherTenantIsUntouched() throws Exception {
        String slug = uniqueSlug();
        String ownerA = uniqueEmail();
        register(registerJson("Business A", slug, "Europe/Berlin", ownerA, PASSWORD))
                .andExpect(status().isCreated());

        String ownerB = uniqueEmail();
        register(registerJson("Business B", slug, "Europe/London", ownerB, PASSWORD))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(TenantService.SLUG_NOT_AVAILABLE));

        assertThat(appUserRepository.existsByEmail(ownerB)).isFalse();
        Map<String, Object> tenantA = jdbc.queryForMap("""
                select t.name, t.timezone, u.email
                from tenant t join app_user u on u.tenant_id = t.id
                where t.slug = ?""", slug);
        assertThat(tenantA).containsEntry("name", "Business A")
                .containsEntry("timezone", "Europe/Berlin")
                .containsEntry("email", ownerA);
    }

    @Test
    void takenEmailIs409WithoutRevealingTheOtherTenant() throws Exception {
        String slugA = uniqueSlug();
        String email = uniqueEmail();
        register(registerJson("Business A", slugA, "Europe/Berlin", email, PASSWORD))
                .andExpect(status().isCreated());

        String slugB = uniqueSlug();
        register(registerJson("Business B", slugB, "Europe/Berlin", email.toUpperCase(), PASSWORD))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("An account with this email already exists."))
                .andExpect(content().string(not(containsString(slugA))))
                .andExpect(content().string(not(containsString("Business A"))));

        assertThat(tenantRepository.existsBySlug(slugB)).isFalse();
    }
}
