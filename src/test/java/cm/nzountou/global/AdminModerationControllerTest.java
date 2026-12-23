package cm.nzountou.global;

import cm.nzountou.global.modules.iam.AuthDtos;
import cm.nzountou.global.modules.iam.AuthSurface;
import cm.nzountou.global.modules.iam.TotpService;
import cm.nzountou.global.modules.iam.UserEntity;
import cm.nzountou.global.modules.iam.UserRepository;
import cm.nzountou.global.modules.iam.UserRole;
import cm.nzountou.global.modules.immo.ImmoCategory;
import cm.nzountou.global.modules.immo.ImmoDtos;
import cm.nzountou.global.modules.immo.ImmoOfferStatus;
import cm.nzountou.global.modules.immo.LandTitleStatus;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AdminModerationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TotpService totpService;

    private String loginUser(String phone, String name, UserRole role) throws Exception {
        String secret = totpService.generateBase32Secret();
        UserEntity user = userRepository.findByPhoneE164(phone).orElseGet(UserEntity::new);
        user.setPhoneE164(phone);
        user.setFullName(name);
        user.setRole(role);
        user.setCity("Yaoundé");
        user.setPasswordHash(passwordEncoder.encode("Secret123"));
        user.setTotpSecretEnc(totpService.encryptSecret(secret));
        user.setVerified(true);
        user.setPartnerCertified(true);
        user.setActive(true);
        userRepository.save(user);

        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.LoginRequest(
                                phone, "Secret123", totpService.generateCurrentCode(secret), AuthSurface.BACKOFFICE))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }

    @Test
    void listsPendingPartnerOfferForAdminAndRemovesAfterApproval() throws Exception {
        String partnerToken = loginUser("+237677200001", "Partner Mod", UserRole.PARTNER);
        String adminToken = loginUser("+237677200002", "Admin Mod", UserRole.ADMIN);

        MvcResult createdRes = mockMvc.perform(post("/api/v1/immo")
                        .header("Authorization", "Bearer " + partnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.CreatePropertyRequest(
                                ImmoCategory.LAND,
                                "Terrain Modération Test",
                                "Terrain titré pour test modération admin",
                                "Yaoundé",
                                "Odza",
                                20_000_000L,
                                null,
                                500_000L,
                                null,
                                false,
                                null,
                                LandTitleStatus.TF_IN_HAND,
                                true
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn();

        JsonNode created = objectMapper.readTree(createdRes.getResponse().getContentAsString());
        UUID id = UUID.fromString(created.get("id").asText());
        String refCode = created.get("refCode").asText();

        mockMvc.perform(get("/api/v1/admin/offers?status=PENDING&pillar=IMMO")
                        .header("Authorization", "Bearer " + partnerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/admin/offers?status=PENDING&pillar=IMMO")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].refCode", hasItem(refCode)));

        mockMvc.perform(patch("/api/v1/immo/" + id + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.UpdateImmoStatusRequest(ImmoOfferStatus.ACTIVE))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/admin/offers?status=PENDING&pillar=IMMO")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].refCode", not(hasItem(refCode))));
    }
}
