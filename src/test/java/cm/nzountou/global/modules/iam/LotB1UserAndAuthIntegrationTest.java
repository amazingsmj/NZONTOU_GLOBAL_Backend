package cm.nzountou.global.modules.iam;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LotB1UserAndAuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserSessionRepository sessionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TotpService totpService;

    @BeforeEach
    void cleanDb() {
        sessionRepository.deleteAll();
        userRepository.deleteAll();
    }

    private UserEntity createUserWithTotp(String phone, String name, UserRole role, String rawPassword, String totpSecret) {
        UserEntity u = new UserEntity();
        u.setPhoneE164(phone);
        u.setFullName(name);
        u.setRole(role);
        u.setCity("Yaoundé");
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        if (totpSecret != null) {
            u.setTotpSecretEnc(totpService.encryptSecret(totpSecret));
        }
        u.setVerified(true);
        u.setPartnerCertified(role != UserRole.BUYER);
        u.setActive(true);
        return userRepository.save(u);
    }

    private JsonNode login(String identifier, String password, String totpCode, AuthSurface surface) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AuthDtos.LoginRequest(identifier, password, totpCode, surface))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    @Test
    void registerNormalizesPhoneForcesBuyerBlocksBackofficeAndPreventsDuplicates() throws Exception {
        // BACKOFFICE interdit
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.RegisterRequest(
                                "655190279", "Client Web", "Douala", "Pass1234", AuthSurface.BACKOFFICE))))
                .andExpect(status().isForbidden());

        // Mot de passe faible rejeté
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.RegisterRequest(
                                "655190279", "Client Web", "Douala", "short", AuthSurface.WEB_PUBLIC))))
                .andExpect(status().isBadRequest());

        // Inscription valide avec normalisation 655190279 -> +237655190279
        MvcResult regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.RegisterRequest(
                                "655190279", "Client Web", "Douala", "Pass1234", AuthSurface.WEB_PUBLIC))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.user.phoneE164").value("+237655190279"))
                .andExpect(jsonPath("$.user.role").value("BUYER"))
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();
        assertThat(objectMapper.readTree(regRes.getResponse().getContentAsString()).get("user").get("fullName").asText())
                .isEqualTo("Client Web");

        // Doublon rejeté en 409
        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.RegisterRequest(
                                "+237655190279", "Autre", "Yaoundé", "Pass1234", AuthSurface.WEB_PUBLIC))))
                .andExpect(status().isConflict());

        // Login possible avec numéro local
        login("655190279", "Pass1234", null, AuthSurface.WEB_PUBLIC);
    }

    @Test
    void profileUpdateAndChangePasswordRevokeExistingSessions() throws Exception {
        createUserWithTotp("+237690112200", "Initial Name", UserRole.BUYER, "OldPass12", null);
        JsonNode session = login("+237690112200", "OldPass12", null, AuthSurface.WEB_PUBLIC);
        String access = session.get("accessToken").asText();
        String refresh = session.get("refreshToken").asText();

        mockMvc.perform(patch("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.UpdateProfileRequest("Nouveau Nom", "Kribi"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Nouveau Nom"))
                .andExpect(jsonPath("$.city").value("Kribi"))
                .andExpect(jsonPath("$.role").value("BUYER"));

        // Mauvais mot de passe actuel -> 401
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.ChangePasswordRequest("WrongPass1", "NewPass99"))))
                .andExpect(status().isUnauthorized());

        // Identique -> 400
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.ChangePasswordRequest("OldPass12", "OldPass12"))))
                .andExpect(status().isBadRequest());

        // Valide -> 204 + révocation refresh
        mockMvc.perform(post("/api/v1/auth/change-password")
                        .header("Authorization", "Bearer " + access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.ChangePasswordRequest("OldPass12", "NewPass99"))))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.RefreshRequest(refresh))))
                .andExpect(status().isUnauthorized());

        login("+237690112200", "NewPass99", null, AuthSurface.WEB_PUBLIC);
    }

    @Test
    void totpEnrollmentSetupAndConfirmEnableTwoFactorOnLogin() throws Exception {
        createUserWithTotp("+237690112201", "Buyer TwoFA", UserRole.BUYER, "PassTwo2", null);
        String access = login("+237690112201", "PassTwo2", null, AuthSurface.WEB_PUBLIC).get("accessToken").asText();

        // Setup requiert le bon mot de passe courant
        mockMvc.perform(post("/api/v1/auth/totp/setup")
                        .header("Authorization", "Bearer " + access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.TotpSetupRequest("WrongPass1"))))
                .andExpect(status().isUnauthorized());

        MvcResult setupRes = mockMvc.perform(post("/api/v1/auth/totp/setup")
                        .header("Authorization", "Bearer " + access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.TotpSetupRequest("PassTwo2"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.base32Secret").isNotEmpty())
                .andExpect(jsonPath("$.otpauthUri", startsWith("otpauth://totp/NZOUNTOU")))
                .andExpect(jsonPath("$.setupToken").isNotEmpty())
                .andReturn();

        JsonNode setup = objectMapper.readTree(setupRes.getResponse().getContentAsString());
        String secret = setup.get("base32Secret").asText();
        String setupToken = setup.get("setupToken").asText();

        // Mauvais code -> 401
        mockMvc.perform(post("/api/v1/auth/totp/confirm")
                        .header("Authorization", "Bearer " + access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.TotpConfirmRequest(setupToken, "000000"))))
                .andExpect(status().isUnauthorized());

        // Code valide -> active 2FA
        String validCode = totpService.generateCurrentCode(secret);
        mockMvc.perform(post("/api/v1/auth/totp/confirm")
                        .header("Authorization", "Bearer " + access)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.TotpConfirmRequest(setupToken, validCode))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totpEnabled").value(true));

        // Désormais un rôle partenaire promu aura besoin du TOTP pour se connecter
        UserEntity u = userRepository.findByPhoneE164("+237690112201").orElseThrow();
        u.setRole(UserRole.PARTNER);
        userRepository.save(u);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.LoginRequest("+237690112201", "PassTwo2", null, AuthSurface.BACKOFFICE))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminUsersCrudEnforcesRbacAntiEscalationAndRevokesSessions() throws Exception {
        String saSecret = totpService.generateBase32Secret();
        UserEntity sa = createUserWithTotp("+237677000010", "Root SA", UserRole.SUPER_ADMIN, "RootPass1", saSecret);
        String saToken = login(sa.getPhoneE164(), "RootPass1", totpService.generateCurrentCode(saSecret), AuthSurface.BACKOFFICE)
                .get("accessToken").asText();

        // SUPER_ADMIN crée un ADMIN et un PARTNER
        MvcResult adminCreateRes = mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + saToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.AdminCreateUserRequest(
                                "677000011", "Ops Admin", "NZOUNTOU", UserRole.ADMIN, "Yaoundé", "AdminPass1", true))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.phoneE164").value("+237677000011"))
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andReturn();
        String adminId = objectMapper.readTree(adminCreateRes.getResponse().getContentAsString()).get("id").asText();

        // Activer TOTP sur l'ADMIN pour le connecter
        UserEntity adminEntity = userRepository.findByPhoneE164("+237677000011").orElseThrow();
        String adminSecret = totpService.generateBase32Secret();
        adminEntity.setTotpSecretEnc(totpService.encryptSecret(adminSecret));
        userRepository.save(adminEntity);
        String adminToken = login(adminEntity.getPhoneE164(), "AdminPass1", totpService.generateCurrentCode(adminSecret), AuthSurface.BACKOFFICE)
                .get("accessToken").asText();

        // ADMIN crée un PARTNER
        MvcResult partnerRes = mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.AdminCreateUserRequest(
                                "677000012", "Peinta Auto", "PEINTA AUTO", UserRole.PARTNER, "Douala", "Partner12", false))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.role").value("PARTNER"))
                .andReturn();
        String partnerId = objectMapper.readTree(partnerRes.getResponse().getContentAsString()).get("id").asText();

        // ADMIN ne peut PAS créer un ADMIN ni reset-totp un ADMIN
        mockMvc.perform(post("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.AdminCreateUserRequest(
                                "677000013", "Fake Admin", null, UserRole.ADMIN, "Yaoundé", "AdminPass1", true))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/admin/users/" + adminId + "/reset-totp")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());

        // PARTNER refusé sur /api/v1/admin/users
        UserEntity partnerEntity = userRepository.findByPhoneE164("+237677000012").orElseThrow();
        String partnerSecret = totpService.generateBase32Secret();
        partnerEntity.setTotpSecretEnc(totpService.encryptSecret(partnerSecret));
        userRepository.save(partnerEntity);
        JsonNode partnerSession = login(partnerEntity.getPhoneE164(), "Partner12", totpService.generateCurrentCode(partnerSecret), AuthSurface.BACKOFFICE);
        String partnerAccess = partnerSession.get("accessToken").asText();
        String partnerRefresh = partnerSession.get("refreshToken").asText();

        mockMvc.perform(get("/api/v1/admin/users")
                        .header("Authorization", "Bearer " + partnerAccess))
                .andExpect(status().isForbidden());

        // Recherche filtrée PG16-safe
        mockMvc.perform(get("/api/v1/admin/users")
                        .param("role", "PARTNER")
                        .param("active", "true")
                        .param("q", "peinta")
                        .header("Authorization", "Bearer " + saToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(partnerId));

        // SUPER_ADMIN ne peut pas s'auto-désactiver
        mockMvc.perform(patch("/api/v1/admin/users/" + sa.getId())
                        .header("Authorization", "Bearer " + saToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.AdminUpdateUserRequest(
                                null, null, null, null, null, false))))
                .andExpect(status().isBadRequest());

        // Désactivation + certification du partenaire révoque sa session
        mockMvc.perform(patch("/api/v1/admin/users/" + partnerId)
                        .header("Authorization", "Bearer " + saToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.AdminUpdateUserRequest(
                                null, null, null, null, true, false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.partnerCertified").value(true))
                .andExpect(jsonPath("$.active").value(false));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.RefreshRequest(partnerRefresh))))
                .andExpect(status().isUnauthorized());

        // SUPER_ADMIN réinitialise mot de passe et TOTP
        mockMvc.perform(post("/api/v1/admin/users/" + partnerId + "/reset-password")
                        .header("Authorization", "Bearer " + saToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.AdminResetPasswordRequest("ResetPass9"))))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/admin/users/" + partnerId + "/reset-totp")
                        .header("Authorization", "Bearer " + saToken))
                .andExpect(status().isNoContent());

        assertThat(userRepository.findByPhoneE164("+237677000012").orElseThrow().isTotpEnabled()).isFalse();
    }
}
