package cm.nzountou.global;

import cm.nzountou.global.modules.ai.AiDtos;
import cm.nzountou.global.modules.feed.AlertChannel;
import cm.nzountou.global.modules.feed.FeedDtos;
import cm.nzountou.global.modules.feed.PillarCode;
import cm.nzountou.global.modules.iam.AuthDtos;
import cm.nzountou.global.modules.iam.AuthSurface;
import cm.nzountou.global.modules.iam.TotpService;
import cm.nzountou.global.modules.iam.UserEntity;
import cm.nzountou.global.modules.iam.UserRepository;
import cm.nzountou.global.modules.iam.UserRole;
import cm.nzountou.global.modules.immo.ImmoCategory;
import cm.nzountou.global.modules.immo.ImmoDtos;
import cm.nzountou.global.modules.immo.LandTitleStatus;
import cm.nzountou.global.modules.media.AssetKind;
import cm.nzountou.global.modules.media.MediaDtos;
import cm.nzountou.global.modules.media.ScanStatus;
import cm.nzountou.global.modules.media.ServiceDomain;
import cm.nzountou.global.modules.media.VisibilityLevel;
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

import java.math.BigDecimal;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LotB3VaultAiAlertsIntegrationTest {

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

    private String loginUser(String phone, String name, UserRole role, AuthSurface surface) throws Exception {
        String secret = role == UserRole.BUYER ? null : totpService.generateBase32Secret();
        UserEntity u = userRepository.findByPhoneE164(phone).orElseGet(UserEntity::new);
        u.setPhoneE164(phone);
        u.setFullName(name);
        u.setRole(role);
        u.setCity("Yaoundé");
        u.setPasswordHash(passwordEncoder.encode("Secret123"));
        if (secret != null) {
            u.setTotpSecretEnc(totpService.encryptSecret(secret));
        }
        u.setVerified(true);
        u.setPartnerCertified(role != UserRole.BUYER);
        u.setActive(true);
        userRepository.save(u);

        String totp = secret != null ? totpService.generateCurrentCode(secret) : null;
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.LoginRequest(phone, "Secret123", totp, surface))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asText();
    }

    @Test
    void privateVaultDownloadUrlEnforcesScanStatusAndOwnership() throws Exception {
        String adminToken = loginUser("+237677300001", "Admin B3", UserRole.ADMIN, AuthSurface.BACKOFFICE);
        String ownerToken = loginUser("+237677300002", "Owner B3", UserRole.PARTNER, AuthSurface.BACKOFFICE);
        String otherPartnerToken = loginUser("+237677300003", "Other B3", UserRole.PARTNER, AuthSurface.BACKOFFICE);
        String buyerToken = loginUser("+237677300004", "Buyer B3", UserRole.BUYER, AuthSurface.WEB_PUBLIC);

        MvcResult propRes = mockMvc.perform(post("/api/v1/immo")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.CreatePropertyRequest(
                                ImmoCategory.LAND, "Terrain Vault B3", "TF scanné", "Yaoundé", "Odza",
                                30_000_000L, null, 1_000_000L, BigDecimal.valueOf(500), false, null,
                                LandTitleStatus.TF_IN_HAND, true))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID propId = UUID.fromString(objectMapper.readTree(propRes.getResponse().getContentAsString()).get("id").asText());

        MvcResult pdfRes = mockMvc.perform(post("/api/v1/media/presign")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.PresignRequest(
                                ServiceDomain.IMMO, propId, AssetKind.PDF, VisibilityLevel.PRIVATE_VAULT,
                                "titre_foncier.pdf", "application/pdf", false, (short) 0, null))))
                .andExpect(status().isCreated())
                .andReturn();
        String pdfId = objectMapper.readTree(pdfRes.getResponse().getContentAsString()).get("assetId").asText();

        // PENDING -> 409
        mockMvc.perform(get("/api/v1/media/assets/" + pdfId + "/download-url")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isConflict());

        // Passage CLEAN
        mockMvc.perform(patch("/api/v1/media/assets/" + pdfId + "/scan")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.ScanUpdateRequest(ScanStatus.CLEAN, null))))
                .andExpect(status().isOk());

        // Propriétaire et ADMIN -> 200 avec URL vault
        mockMvc.perform(get("/api/v1/media/assets/" + pdfId + "/download-url")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visibility").value("PRIVATE_VAULT"))
                .andExpect(jsonPath("$.expiresInSeconds").value(300))
                .andExpect(jsonPath("$.downloadUrl", containsString("nzountou-private-vault")));

        mockMvc.perform(get("/api/v1/media/assets/" + pdfId + "/download-url")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Autre partenaire et BUYER -> 403
        mockMvc.perform(get("/api/v1/media/assets/" + pdfId + "/download-url")
                        .header("Authorization", "Bearer " + otherPartnerToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/media/assets/" + pdfId + "/download-url")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isForbidden());

        // Média INFECTED -> 403 même pour l'owner
        MvcResult badRes = mockMvc.perform(post("/api/v1/media/presign")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.PresignRequest(
                                ServiceDomain.IMMO, propId, AssetKind.PDF, VisibilityLevel.PRIVATE_VAULT,
                                "malware.pdf", "application/pdf", false, (short) 1, null))))
                .andExpect(status().isCreated())
                .andReturn();
        String badId = objectMapper.readTree(badRes.getResponse().getContentAsString()).get("assetId").asText();

        mockMvc.perform(patch("/api/v1/media/assets/" + badId + "/scan")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.ScanUpdateRequest(ScanStatus.INFECTED, null))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/media/assets/" + badId + "/download-url")
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void aiExtractOfferBlocksBuyerAndExtractsCameroonListingHeuristically() throws Exception {
        String buyerToken = loginUser("+237677300010", "Buyer AI", UserRole.BUYER, AuthSurface.WEB_PUBLIC);
        String adminToken = loginUser("+237677300011", "Admin AI", UserRole.ADMIN, AuthSurface.BACKOFFICE);

        mockMvc.perform(post("/api/v1/ai/extract-offer")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AiDtos.ExtractOfferRequest("Terrain Odza 24M"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/ai/extract-offer")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AiDtos.ExtractOfferRequest(
                                "Terrain titré 600m2 à Odza Yaoundé\nPrix: 24M FCFA\n1 seul signataire"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pillar").value("IMMO"))
                .andExpect(jsonPath("$.category").value("LAND"))
                .andExpect(jsonPath("$.city").value("Yaoundé"))
                .andExpect(jsonPath("$.neighborhood").value("Odza"))
                .andExpect(jsonPath("$.priceFcfa").value(24_000_000))
                .andExpect(jsonPath("$.source").value("HEURISTIC"));
    }

    @Test
    void alertMatchingReturnsRelevantOffersAndSupportsToggleWithBola() throws Exception {
        String adminToken = loginUser("+237677300021", "Admin AL", UserRole.ADMIN, AuthSurface.BACKOFFICE);
        String buyer1 = loginUser("+237677300022", "Buyer 1", UserRole.BUYER, AuthSurface.WEB_PUBLIC);
        String buyer2 = loginUser("+237677300023", "Buyer 2", UserRole.BUYER, AuthSurface.WEB_PUBLIC);

        // Publier 2 biens IMMO
        mockMvc.perform(post("/api/v1/immo")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.CreatePropertyRequest(
                                ImmoCategory.LAND, "Terrain Odza AlertMatch", "TF en main", "Yaoundé", "Odza",
                                24_000_000L, null, 0L, BigDecimal.valueOf(500), false, null,
                                LandTitleStatus.TF_IN_HAND, true))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/immo")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.CreatePropertyRequest(
                                ImmoCategory.VILLA, "Villa Luxe Bastos AlertSkip", "Piscine", "Yaoundé", "Bastos",
                                180_000_000L, null, 0L, BigDecimal.valueOf(800), false, null,
                                LandTitleStatus.TF_IN_HAND, true))))
                .andExpect(status().isCreated());

        MvcResult alertRes = mockMvc.perform(post("/api/v1/alerts")
                        .header("Authorization", "Bearer " + buyer1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new FeedDtos.AlertRequest(
                                PillarCode.IMMO, "Yaoundé", 30_000_000L, "AlertMatch", AlertChannel.BOTH))))
                .andExpect(status().isCreated())
                .andReturn();
        String alertId = objectMapper.readTree(alertRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(get("/api/v1/alerts/" + alertId + "/matches")
                        .header("Authorization", "Bearer " + buyer1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.matchCount").value(1))
                .andExpect(jsonPath("$.items[0].neighborhood").value("Odza"));

        mockMvc.perform(get("/api/v1/alerts/matches")
                        .header("Authorization", "Bearer " + buyer1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].matchCount").value(1));

        // BOLA : buyer2 bloqué
        mockMvc.perform(get("/api/v1/alerts/" + alertId + "/matches")
                        .header("Authorization", "Bearer " + buyer2))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/v1/alerts/" + alertId)
                        .header("Authorization", "Bearer " + buyer2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new FeedDtos.AlertToggleRequest(false))))
                .andExpect(status().isForbidden());

        // Désactivation retire des matches globaux
        mockMvc.perform(patch("/api/v1/alerts/" + alertId)
                        .header("Authorization", "Bearer " + buyer1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new FeedDtos.AlertToggleRequest(false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(get("/api/v1/alerts/matches")
                        .header("Authorization", "Bearer " + buyer1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
