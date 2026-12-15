package cm.nzountou.global.modules.auth;

import cm.nzountou.global.domain.enums.UserRole;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.SpyBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthFlowIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private UserSessionRepository sessionRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private TotpService totpService;

    @SpyBean private OtpDeliveryGateway otpDeliveryGateway;

    @BeforeEach
    void setUp() {
        sessionRepository.deleteAll();
        userRepository.deleteAll();
        reset(otpDeliveryGateway);
    }

    @Test
    void buyerOtpFlowShouldAuthenticateAndNeverExposeOtpOrSecrets() throws Exception {
        String phone = "+237690000101";

        MvcResult reqRes = mockMvc.perform(post("/api/v1/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phoneE164":"%s"}
                                """.formatted(phone)))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("OTP_SENT"))
                .andReturn();

        assertThat(reqRes.getResponse().getContentAsString()).doesNotContain("\"code\"");

        ArgumentCaptor<String> codeCaptor = ArgumentCaptor.forClass(String.class);
        verify(otpDeliveryGateway, atLeastOnce()).sendOtp(eq(phone), codeCaptor.capture());
        String otp = codeCaptor.getValue();
        assertThat(otp).matches("^\\d{6}$");

        MvcResult verifyRes = mockMvc.perform(post("/api/v1/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phoneE164":"%s","code":"%s","fullName":"Jean Acheteur","surface":"MOBILE"}
                                """.formatted(phone, otp)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("BUYER"))
                .andExpect(jsonPath("$.user.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.user.totpSecretEnc").doesNotExist())
                .andReturn();

        JsonNode json = objectMapper.readTree(verifyRes.getResponse().getContentAsString());
        String accessToken = json.get("accessToken").asText();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phoneE164").value(phone))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andExpect(jsonPath("$.totpSecretEnc").doesNotExist());
    }

    @Test
    void otpShouldInvalidateAfterFiveWrongAttemptsAndRateLimitAfterThreeRequests() throws Exception {
        String phone = "+237690000202";

        mockMvc.perform(post("/api/v1/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phoneE164\":\"" + phone + "\"}"))
                .andExpect(status().isAccepted());

        ArgumentCaptor<String> codeCaptor = ArgumentCaptor.forClass(String.class);
        verify(otpDeliveryGateway).sendOtp(eq(phone), codeCaptor.capture());
        String realOtp = codeCaptor.getValue();
        String wrongOtp = realOtp.equals("000000") ? "111111" : "000000";

        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/otp/verify")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"phoneE164":"%s","code":"%s","surface":"WEB_PUBLIC"}
                                    """.formatted(phone, wrongOtp)))
                    .andExpect(status().isUnauthorized());
        }

        // Même le vrai code OTP doit désormais être rejeté (invalidé après 5 essais)
        mockMvc.perform(post("/api/v1/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phoneE164":"%s","code":"%s","surface":"WEB_PUBLIC"}
                                """.formatted(phone, realOtp)))
                .andExpect(status().isUnauthorized());

        // 2 autres requêtes OTP passent (total 3), la 4e dans la fenêtre doit renvoyer 429 Too Many Requests
        String rateLimitedPhone = "+237690000203";
        for (int i = 0; i < 3; i++) {
            mockMvc.perform(post("/api/v1/auth/otp/request")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"phoneE164\":\"" + rateLimitedPhone + "\"}"))
                    .andExpect(status().isAccepted());
        }
        mockMvc.perform(post("/api/v1/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phoneE164\":\"" + rateLimitedPhone + "\"}"))
                .andExpect(status().isTooManyRequests());
    }

    @Test
    void adminAndPartnerShouldBeBlockedFromOtpOnlyLoginAndRequirePasswordPlusTotpOnBackoffice() throws Exception {
        String adminPhone = "+237690000303";
        String totpSecret = totpService.generateBase32Secret();

        UserEntity admin = new UserEntity();
        admin.setPhoneE164(adminPhone);
        admin.setEmail("admin@nzountou.cm");
        admin.setFullName("Dylan Admin");
        admin.setRole(UserRole.ADMIN);
        admin.setPasswordHash(passwordEncoder.encode("StrongAdmin#2026"));
        admin.setTotpSecretEnc(totpService.encryptSecret(totpSecret));
        admin.setTotpEnabled(true);
        admin.setVerified(true);
        admin.setActive(true);
        userRepository.save(admin);

        // Vérifie que le secret stocké en base est bien chiffré AES-256-GCM (jamais en clair Base32)
        assertThat(admin.getTotpSecretEnc()).isNotEqualTo(totpSecret);

        // Anti-SIM Swap : OTP WhatsApp refusé pour ADMIN/PARTNER
        mockMvc.perform(post("/api/v1/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"phoneE164\":\"" + adminPhone + "\"}"))
                .andExpect(status().isForbidden());

        // Login Backoffice sans code TOTP ou code invalide -> 401
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identifier":"admin@nzountou.cm","password":"StrongAdmin#2026","totpCode":"000000","surface":"BACKOFFICE"}
                                """))
                .andExpect(status().isUnauthorized());

        // Login Backoffice avec mot de passe + TOTP valide -> 200
        String validTotp = totpService.generateCurrentCode(totpSecret);
        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identifier":"admin@nzountou.cm","password":"StrongAdmin#2026","totpCode":"%s","surface":"BACKOFFICE"}
                                """.formatted(validTotp)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andReturn();

        JsonNode tokens1 = objectMapper.readTree(loginRes.getResponse().getContentAsString());
        String refresh1 = tokens1.get("refreshToken").asText();

        // Rotation du refresh token -> OK
        MvcResult refreshRes = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh1 + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();

        String refresh2 = objectMapper.readTree(refreshRes.getResponse().getContentAsString())
                .get("refreshToken").asText();
        assertThat(refresh2).isNotEqualTo(refresh1);

        // Réutilisation de refresh1 (vol de token) -> 401 ET révocation de toute la famille (refresh2 invalidé aussi)
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh1 + "\"}"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh2 + "\"}"))
                .andExpect(status().isUnauthorized());

        // Anti-replay TOTP : réutiliser le même code TOTP dans la même fenêtre doit être rejeté (401)
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identifier":"admin@nzountou.cm","password":"StrongAdmin#2026","totpCode":"%s","surface":"BACKOFFICE"}
                                """.formatted(validTotp)))
                .andExpect(status().isUnauthorized());

        // Déconnexion propre + invalidation session
        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"refreshToken\":\"" + refresh2 + "\"}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void loginBruteForceShouldRateLimitAfterFiveFailuresAndMalformedJwtShouldReturn401() throws Exception {
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"identifier":"nobody@nzountou.cm","password":"WrongPass#123","surface":"WEB_PUBLIC"}
                                    """))
                    .andExpect(status().isUnauthorized());
        }
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identifier":"nobody@nzountou.cm","password":"WrongPass#123","surface":"WEB_PUBLIC"}
                                """))
                .andExpect(status().isTooManyRequests());

        // JWT malformé ne doit jamais produire une erreur 500
        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer invalid.jwt.token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void buyerCannotLoginToBackofficeSurface() throws Exception {
        UserEntity buyer = new UserEntity();
        buyer.setPhoneE164("+237690000404");
        buyer.setFullName("Client Web");
        buyer.setRole(UserRole.BUYER);
        buyer.setPasswordHash(passwordEncoder.encode("BuyerPass#2026"));
        buyer.setVerified(true);
        buyer.setActive(true);
        userRepository.save(buyer);

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"identifier":"+237690000404","password":"BuyerPass#2026","surface":"BACKOFFICE"}
                                """))
                .andExpect(status().isForbidden());
    }
}
