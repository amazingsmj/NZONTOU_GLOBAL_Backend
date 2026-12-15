package cm.nzountou.global;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PlatformMetaAndHealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthEndpointShouldBePublicAndUpWithoutExposingSnapshotVersion() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.service").value("nzountou-global-api"))
                .andExpect(jsonPath("$.version").doesNotExist());
    }

    @Test
    void actuatorHealthShouldBePublicWhileActuatorInfoFailsClosed() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void pillarsMetadataShouldExposeAllFiveOfficialPillarsWithoutNzountouPrefix() throws Exception {
        mockMvc.perform(get("/api/v1/meta/pillars"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(5)))
                .andExpect(jsonPath("$[*].code", hasItem("IMMO")))
                .andExpect(jsonPath("$[*].code", hasItem("AUTO")))
                .andExpect(jsonPath("$[*].code", hasItem("EVENTS")))
                .andExpect(jsonPath("$[*].code", hasItem("TRAVEL")))
                .andExpect(jsonPath("$[*].code", hasItem("PS")))
                .andExpect(jsonPath("$[0].label").value("IMMO"))
                .andExpect(jsonPath("$[*].label", not(hasItem(containsString("NZOUNTOU")))));
    }

    @Test
    void unknownPublicMetaSubpathShouldReturn404Not500() throws Exception {
        mockMvc.perform(get("/api/v1/meta/nonexistent"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void arbitraryProtectedEndpointShouldFailClosedWithoutAuth() throws Exception {
        mockMvc.perform(get("/api/v1/admin/ping"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void corsShouldAllowOfficialDomainAndRejectUntrustedOrigin() throws Exception {
        mockMvc.perform(options("/api/v1/meta/pillars")
                        .header("Origin", "https://nzountou.cm")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://nzountou.cm"));

        mockMvc.perform(options("/api/v1/meta/pillars")
                        .header("Origin", "https://evil.example.com")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
}
