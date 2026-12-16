package cm.nzountou.global.modules.iam;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthFlowIntegrationTest {

    @TestConfiguration
    static class TestOtpCaptureConfig {
        final Map<String, String> lastOtpByPhone = new ConcurrentHashMap<>();

        @Bean
        @Primary
        OtpDeliveryGateway capturingOtpDeliveryGateway() {
            return (phoneE164, otpCode) -> lastOtpByPhone.put(phoneE164, otpCode);
        }
    }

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

    @Autowired
    private TestOtpCaptureConfig otpCapture;

    @BeforeEach
    void cleanDatabase() {
        sessionRepository.deleteAll();
        userRepository.deleteAll();
        otpCapture.lastOtpByPhone.clear();
    }

    @Test
    void buyerOtpFlowShouldAuthenticateAndBlockBackofficeSurface() throws Exception {
        String phone = "+237690112233";

        mockMvc.perform(post("/api/v1/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.OtpRequest(phone))))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("OTP_SENT"));

        String otp = otpCapture.lastOtpByPhone.get(phone);
        assertThat(otp).matches("^\\d{6}$");

        // OTP interdit sur BACKOFFICE
        mockMvc.perform(post("/api/v1/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AuthDtos.OtpVerifyRequest(phone, otp, "Client Test", "Douala", AuthSurface.BACKOFFICE))))
                .andExpect(status().isForbidden());

        // OTP valide sur WEB_PUBLIC crée le compte BUYER et retourne access + refresh
        MvcResult verifyRes = mockMvc.perform(post("/api/v1/auth/otp/verify")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AuthDtos.OtpVerifyRequest(phone, otp, "Client Test", "Douala", AuthSurface.WEB_PUBLIC))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("BUYER"))
                .andExpect(jsonPath("$.user.phoneE164").value(phone))
                .andReturn();

        JsonNode json = objectMapper.readTree(verifyRes.getResponse().getContentAsString());
        String accessToken = json.get("accessToken").asText();
        String refreshToken = json.get("refreshToken").asText();

        mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Client Test"))
                .andExpect(jsonPath("$.city").value("Douala"));

        // Rotation refresh token
        MvcResult refreshRes = mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.RefreshRequest(refreshToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.refreshToken").isNotEmpty())
                .andReturn();

        String rotatedRefresh = objectMapper.readTree(refreshRes.getResponse().getContentAsString())
                .get("refreshToken").asText();
        assertThat(rotatedRefresh).isNotEqualTo(refreshToken);

        // Réutilisation de l'ancien refresh token révoqué → rejetée + révocation famille
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.RefreshRequest(refreshToken))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.RefreshRequest(rotatedRefresh))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void privilegedAdminShouldRequirePasswordAndTotpAndBeBlockedFromOtp() throws Exception {
        String adminPhone = "+237677000001";
        String totpSecret = totpService.generateBase32Secret();

        UserEntity admin = new UserEntity();
        admin.setPhoneE164(adminPhone);
        admin.setFullName("Super Admin Nzountou");
        admin.setRole(UserRole.ADMIN);
        admin.setCity("Yaoundé");
        admin.setPasswordHash(passwordEncoder.encode("Nzountou!2026"));
        admin.setTotpSecretEnc(totpService.encryptSecret(totpSecret));
        admin.setVerified(true);
        admin.setPartnerCertified(true);
        admin.setActive(true);
        userRepository.save(admin);

        // Anti-énumération : /otp/request sur compte privilégié renvoie 202 sans émettre aucun OTP
        mockMvc.perform(post("/api/v1/auth/otp/request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.OtpRequest(adminPhone))))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("OTP_SENT"));
        assertThat(otpCapture.lastOtpByPhone).doesNotContainKey(adminPhone);

        // Login sans TOTP -> 401 INVALID_CREDENTIALS avec message uniforme (anti-oracle)
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AuthDtos.LoginRequest(adminPhone, "Nzountou!2026", null, AuthSurface.BACKOFFICE))))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value("Identifiants invalides"));

        // Login avec code TOTP courant -> OK
        String totpCode = totpService.generateCurrentCode(totpSecret);
        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new AuthDtos.LoginRequest(adminPhone, "Nzountou!2026", totpCode, AuthSurface.BACKOFFICE))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andExpect(jsonPath("$.user.totpEnabled").value(true))
                .andReturn();

        String refreshToken = objectMapper.readTree(loginRes.getResponse().getContentAsString())
                .get("refreshToken").asText();

        // Logout révoque la session
        mockMvc.perform(post("/api/v1/auth/logout")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.LogoutRequest(refreshToken))))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AuthDtos.RefreshRequest(refreshToken))))
                .andExpect(status().isUnauthorized());
    }
}
