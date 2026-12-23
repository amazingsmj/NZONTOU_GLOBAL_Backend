package cm.nzountou.global;

import cm.nzountou.global.config.NzountouProperties;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles({"test", "prod-ovh"})
class ProdProfileSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private NzountouProperties properties;

    @Test
    void swaggerAndOpenApiDocsShouldBeBlockedInProdOvhProfile() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().isUnauthorized());
        assertThat(properties.getSecurity().isDevAllowNoTotp()).isFalse();
        assertThat(properties.getDevBootstrap().isEnabled()).isFalse();
    }

    @Test
    void localhostCorsShouldBeRejectedInProdOvhProfile() throws Exception {
        mockMvc.perform(options("/api/v1/meta/pillars")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
}
