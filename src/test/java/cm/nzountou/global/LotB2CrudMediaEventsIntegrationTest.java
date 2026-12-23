package cm.nzountou.global;

import cm.nzountou.global.modules.auto.AutoCategory;
import cm.nzountou.global.modules.auto.AutoDtos;
import cm.nzountou.global.modules.auto.SteeringSide;
import cm.nzountou.global.modules.auto.TransmissionType;
import cm.nzountou.global.modules.events.EventCategory;
import cm.nzountou.global.modules.events.EventsDtos;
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
import cm.nzountou.global.modules.media.AssetKind;
import cm.nzountou.global.modules.media.MediaDtos;
import cm.nzountou.global.modules.media.ScanStatus;
import cm.nzountou.global.modules.media.ServiceDomain;
import cm.nzountou.global.modules.media.VisibilityLevel;
import cm.nzountou.global.modules.ps.PsDtos;
import cm.nzountou.global.modules.ps.ServiceCategory;
import cm.nzountou.global.modules.travel.ProgramType;
import cm.nzountou.global.modules.travel.TravelDtos;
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
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class LotB2CrudMediaEventsIntegrationTest {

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
    void immoAndAutoSupportPatchDeleteWithModerationAndBolaChecks() throws Exception {
        String adminToken = loginUser("+237677100001", "Admin B2", UserRole.ADMIN);
        String partnerToken = loginUser("+237677100002", "Partner B2", UserRole.PARTNER);
        String otherPartnerToken = loginUser("+237677100003", "Other B2", UserRole.PARTNER);

        // Partner crée un bien IMMO -> PENDING -> Admin active
        MvcResult propRes = mockMvc.perform(post("/api/v1/immo")
                        .header("Authorization", "Bearer " + partnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.CreatePropertyRequest(
                                ImmoCategory.LAND, "Terrain B2", "Terrain plat", "Yaoundé", "Odza",
                                20_000_000L, 40_000, 1_000_000L, BigDecimal.valueOf(500), false, null,
                                LandTitleStatus.TF_IN_HAND, true))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode propJson = objectMapper.readTree(propRes.getResponse().getContentAsString());
        String propId = propJson.get("id").asText();
        String propRef = propJson.get("refCode").asText();

        mockMvc.perform(patch("/api/v1/immo/" + propId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.UpdateImmoStatusRequest(ImmoOfferStatus.ACTIVE))))
                .andExpect(status().isOk());

        // Autre partenaire refusé en 403
        mockMvc.perform(patch("/api/v1/immo/" + propId)
                        .header("Authorization", "Bearer " + otherPartnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.UpdatePropertyRequest(
                                null, "Piraté", null, null, null, 1_000_000L, null, null, null, null, null, null, null))))
                .andExpect(status().isForbidden());

        // Admin édite prix & titre -> reste ACTIVE et sync feed
        mockMvc.perform(patch("/api/v1/immo/" + propId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.UpdatePropertyRequest(
                                null, "Terrain B2 Modifié", null, null, null, 25_000_000L, null, null, null, null, null, null, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.priceFcfa").value(25_000_000));

        mockMvc.perform(get("/api/v1/feed/" + propRef))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Terrain B2 Modifié"))
                .andExpect(jsonPath("$.priceFcfa").value(25_000_000));

        // Partenaire propriétaire édite son bien ACTIVE -> repasse en PENDING (retiré du feed)
        mockMvc.perform(patch("/api/v1/immo/" + propId)
                        .header("Authorization", "Bearer " + partnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.UpdatePropertyRequest(
                                null, "Terrain B2 Partner Edit", null, null, null, 26_000_000L, null, null, null, null, null, null, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"));

        mockMvc.perform(get("/api/v1/feed/" + propRef))
                .andExpect(status().isNotFound());

        // Suppression IMMO
        mockMvc.perform(delete("/api/v1/immo/" + propId)
                        .header("Authorization", "Bearer " + partnerToken))
                .andExpect(status().isNoContent());

        // AUTO create -> patch -> delete
        MvcResult autoRes = mockMvc.perform(post("/api/v1/auto")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AutoDtos.CreateVehicleRequest(
                                AutoCategory.VTC_YANGO, "Toyota Corolla B2", "Très propre", "Toyota", "Corolla",
                                (short) 2016, (short) 9, TransmissionType.AUTOMATIC, SteeringSide.LHD_DIRECT,
                                true, true, "Yaoundé", 4_500_000L, 200_000L))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode autoJson = objectMapper.readTree(autoRes.getResponse().getContentAsString());
        String autoId = autoJson.get("id").asText();
        String autoRef = autoJson.get("refCode").asText();

        mockMvc.perform(patch("/api/v1/auto/" + autoId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AutoDtos.UpdateVehicleRequest(
                                null, "Toyota Corolla B2 Promo", null, null, null, null, null, null, null, null, null, null, 4_200_000L, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priceFcfa").value(4_200_000));

        mockMvc.perform(delete("/api/v1/auto/" + autoId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/feed/" + autoRef))
                .andExpect(status().isNotFound());
    }

    @Test
    void eventsSupportPatchDeleteListRegistrationsAndQrCheckIn() throws Exception {
        String adminToken = loginUser("+237677100011", "Admin Evt", UserRole.ADMIN);
        String otherPartnerToken = loginUser("+237677100012", "Other Evt", UserRole.PARTNER);

        MvcResult evtRes = mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EventsDtos.CreateEventOfferRequest(
                                EventCategory.OUTING_TICKET, "Sortie Lac B2", "Journée détente", "Yaoundé",
                                "Lac d'Akak", Instant.now().plus(10, ChronoUnit.DAYS), 15_000L, 10))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode evtJson = objectMapper.readTree(evtRes.getResponse().getContentAsString());
        String evtId = evtJson.get("id").asText();
        String evtRef = evtJson.get("refCode").asText();

        // Inscription 3 places
        MvcResult regRes = mockMvc.perform(post("/api/v1/events/" + evtRef + "/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EventsDtos.RegisterEventRequest(
                                "Jean Test", "+237690223344", (short) 3))))
                .andExpect(status().isCreated())
                .andReturn();
        String regId = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("id").asText();

        // Capacité inférieure aux 3 places réservées -> 409
        mockMvc.perform(patch("/api/v1/events/" + evtId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EventsDtos.UpdateEventOfferRequest(
                                null, null, null, null, null, null, null, 2))))
                .andExpect(status().isConflict());

        // Capacité valide 8 -> seatsRemaining recalculé à 5
        mockMvc.perform(patch("/api/v1/events/" + evtId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EventsDtos.UpdateEventOfferRequest(
                                null, "Sortie Lac B2 Updated", null, null, null, null, 18_000L, 8))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.seatsRemaining").value(5))
                .andExpect(jsonPath("$.priceFcfa").value(18_000));

        // Liste des inscrits : 403 autre partenaire, 200 admin
        mockMvc.perform(get("/api/v1/events/" + evtId + "/registrations")
                        .header("Authorization", "Bearer " + otherPartnerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/events/" + evtId + "/registrations")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        // Confirmation puis check-in QR
        MvcResult confRes = mockMvc.perform(patch("/api/v1/events/registrations/" + regId + "/confirm")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn();
        String qrToken = objectMapper.readTree(confRes.getResponse().getContentAsString()).get("qrCodeToken").asText();

        mockMvc.perform(post("/api/v1/events/registrations/verify-qr")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EventsDtos.VerifyQrRequest(qrToken))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CHECKED_IN"));

        // Double scan -> 409 ALREADY_CHECKED_IN
        mockMvc.perform(post("/api/v1/events/registrations/verify-qr")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EventsDtos.VerifyQrRequest(qrToken))))
                .andExpect(status().isConflict());

        // Suppression événement avec inscrits -> 409
        mockMvc.perform(delete("/api/v1/events/" + evtId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // Evénement vide -> 204
        MvcResult emptyEvt = mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EventsDtos.CreateEventOfferRequest(
                                EventCategory.PHOTO, "Shooting Vide", "Test", "Yaoundé", null, null, 50_000L, 5))))
                .andExpect(status().isCreated())
                .andReturn();
        String emptyId = objectMapper.readTree(emptyEvt.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(delete("/api/v1/events/" + emptyId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
    }

    @Test
    void travelPsAndMediaSupportPatchAndDeleteProperly() throws Exception {
        String adminToken = loginUser("+237677100021", "Admin TP", UserRole.ADMIN);

        // TRAVEL create -> file -> DELETE blocked -> empty DELETE OK
        MvcResult trvRes = mockMvc.perform(post("/api/v1/travel")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TravelDtos.CreateTravelOfferRequest(
                                ProgramType.STUDY, "Études Canada B2", "Accompagnement", "Canada", "Yaoundé",
                                "Bac+", "Passeport", 500_000L, true))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode trvJson = objectMapper.readTree(trvRes.getResponse().getContentAsString());
        String trvId = trvJson.get("id").asText();
        String trvRef = trvJson.get("refCode").asText();

        mockMvc.perform(patch("/api/v1/travel/" + trvId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TravelDtos.UpdateTravelOfferRequest(
                                null, "Études Canada B2 Updated", null, null, null, null, null, 550_000L, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priceFcfa").value(550_000));

        mockMvc.perform(post("/api/v1/travel/" + trvRef + "/files")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TravelDtos.CreateTravelFileRequest(
                                "Candidat Test", "+237690554433"))))
                .andExpect(status().isCreated());

        mockMvc.perform(delete("/api/v1/travel/" + trvId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict());

        // PS create -> patch -> delete option -> delete package
        MvcResult psRes = mockMvc.perform(post("/api/v1/ps")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PsDtos.CreateServicePackageRequest(
                                ServiceCategory.COMPANY_FORMATION, "Pack Création B2", "Complet", "RCCM + NIU",
                                175_000L, (short) 7, "Yaoundé",
                                List.of(new PsDtos.CreateOptionInput("Logo Pro", 25_000L, false))))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode psJson = objectMapper.readTree(psRes.getResponse().getContentAsString());
        String psId = psJson.get("id").asText();
        String optionId = psJson.get("options").get(0).get("id").asText();

        mockMvc.perform(patch("/api/v1/ps/" + psId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PsDtos.UpdateServicePackageRequest(
                                null, "Pack Création B2 Updated", null, null, 185_000L, null, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.basePriceFcfa").value(185_000));

        mockMvc.perform(delete("/api/v1/ps/" + psId + "/options/" + optionId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(delete("/api/v1/ps/" + psId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // MEDIA PATCH & DELETE with cover recalculation
        MvcResult propRes = mockMvc.perform(post("/api/v1/immo")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.CreatePropertyRequest(
                                ImmoCategory.VILLA, "Villa Media B2", "Belle villa", "Yaoundé", "Bastos",
                                80_000_000L, null, 2_000_000L, BigDecimal.valueOf(400), false, null,
                                LandTitleStatus.TF_IN_HAND, true))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode propJson = objectMapper.readTree(propRes.getResponse().getContentAsString());
        UUID propUuid = UUID.fromString(propJson.get("id").asText());
        String propRef = propJson.get("refCode").asText();

        MvcResult a1Res = mockMvc.perform(post("/api/v1/media/presign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.PresignRequest(
                                ServiceDomain.IMMO, propUuid, AssetKind.IMAGE, VisibilityLevel.PUBLIC,
                                "photo1.jpg", "image/jpeg", true, (short) 0, null))))
                .andExpect(status().isCreated())
                .andReturn();
        String a1Id = objectMapper.readTree(a1Res.getResponse().getContentAsString()).get("assetId").asText();

        MvcResult a2Res = mockMvc.perform(post("/api/v1/media/presign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.PresignRequest(
                                ServiceDomain.IMMO, propUuid, AssetKind.IMAGE, VisibilityLevel.PUBLIC,
                                "photo2.jpg", "image/jpeg", false, (short) 1, null))))
                .andExpect(status().isCreated())
                .andReturn();
        String a2Id = objectMapper.readTree(a2Res.getResponse().getContentAsString()).get("assetId").asText();

        mockMvc.perform(patch("/api/v1/media/assets/" + a1Id + "/scan")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.ScanUpdateRequest(ScanStatus.CLEAN, "immo/p1-thumb.webp"))))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/media/assets/" + a2Id + "/scan")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.ScanUpdateRequest(ScanStatus.CLEAN, "immo/p2-thumb.webp"))))
                .andExpect(status().isOk());

        // Promouvoir photo2 comme cover
        mockMvc.perform(patch("/api/v1/media/assets/" + a2Id)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.UpdateAssetRequest(true, (short) 0))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isCover").value(true));

        mockMvc.perform(get("/api/v1/feed/" + propRef))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coverUrl").value("immo/p2-thumb.webp"));

        // Supprimer photo2 -> photo1 redevient la cover du feed
        mockMvc.perform(delete("/api/v1/media/assets/" + a2Id)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/feed/" + propRef))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coverUrl").value("immo/p1-thumb.webp"));
    }
}
