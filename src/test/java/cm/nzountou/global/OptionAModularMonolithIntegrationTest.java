package cm.nzountou.global;

import cm.nzountou.global.modules.auto.AutoCategory;
import cm.nzountou.global.modules.auto.AutoDtos;
import cm.nzountou.global.modules.auto.AutoOfferStatus;
import cm.nzountou.global.modules.auto.SteeringSide;
import cm.nzountou.global.modules.auto.TransmissionType;
import cm.nzountou.global.modules.auto.VehicleEntity;
import cm.nzountou.global.modules.auto.VehicleRepository;
import cm.nzountou.global.modules.events.EventCategory;
import cm.nzountou.global.modules.events.EventOfferStatus;
import cm.nzountou.global.modules.events.EventRegistrationRepository;
import cm.nzountou.global.modules.events.EventsDtos;
import cm.nzountou.global.modules.feed.AlertChannel;
import cm.nzountou.global.modules.feed.AlertRepository;
import cm.nzountou.global.modules.feed.ContactLeadRepository;
import cm.nzountou.global.modules.feed.FavoriteRepository;
import cm.nzountou.global.modules.feed.FeedDtos;
import cm.nzountou.global.modules.feed.FeedItemRepository;
import cm.nzountou.global.modules.feed.PillarCode;
import cm.nzountou.global.modules.iam.AuthSurface;
import cm.nzountou.global.modules.iam.JwtService;
import cm.nzountou.global.modules.iam.UserEntity;
import cm.nzountou.global.modules.iam.UserRepository;
import cm.nzountou.global.modules.iam.UserRole;
import cm.nzountou.global.modules.immo.ImmoCategory;
import cm.nzountou.global.modules.immo.ImmoDtos;
import cm.nzountou.global.modules.immo.ImmoOfferStatus;
import cm.nzountou.global.modules.immo.LandTitleStatus;
import cm.nzountou.global.modules.immo.PropertyEntity;
import cm.nzountou.global.modules.immo.PropertyRepository;
import cm.nzountou.global.modules.media.AssetKind;
import cm.nzountou.global.modules.media.DuplicateFlagRepository;
import cm.nzountou.global.modules.media.MediaAssetRepository;
import cm.nzountou.global.modules.media.MediaDtos;
import cm.nzountou.global.modules.media.ServiceDomain;
import cm.nzountou.global.modules.media.VisibilityLevel;
import cm.nzountou.global.modules.outbox.FreshnessExpirationService;
import cm.nzountou.global.modules.outbox.OutboxEventRepository;
import cm.nzountou.global.modules.outbox.OutboxStatus;
import cm.nzountou.global.modules.ps.PsDtos;
import cm.nzountou.global.modules.ps.PsOfferStatus;
import cm.nzountou.global.modules.ps.ServiceCategory;
import cm.nzountou.global.modules.travel.FileStage;
import cm.nzountou.global.modules.travel.ProgramType;
import cm.nzountou.global.modules.travel.TravelDtos;
import cm.nzountou.global.modules.travel.TravelOfferStatus;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OptionAModularMonolithIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JwtService jwtService;
    @Autowired private UserRepository userRepository;
    @Autowired private PropertyRepository propertyRepository;
    @Autowired private VehicleRepository vehicleRepository;
    @Autowired private FeedItemRepository feedItemRepository;
    @Autowired private FavoriteRepository favoriteRepository;
    @Autowired private AlertRepository alertRepository;
    @Autowired private ContactLeadRepository contactLeadRepository;
    @Autowired private OutboxEventRepository outboxEventRepository;
    @Autowired private EventRegistrationRepository eventRegistrationRepository;
    @Autowired private MediaAssetRepository mediaAssetRepository;
    @Autowired private DuplicateFlagRepository duplicateFlagRepository;
    @Autowired private FreshnessExpirationService freshnessExpirationService;

    private String partnerToken;
    private String otherPartnerToken;
    private String buyerToken;
    private String adminToken;

    @BeforeEach
    void setupUsersAndClean() {
        contactLeadRepository.deleteAll();
        favoriteRepository.deleteAll();
        alertRepository.deleteAll();
        feedItemRepository.deleteAll();
        outboxEventRepository.deleteAll();
        duplicateFlagRepository.deleteAll();
        mediaAssetRepository.deleteAll();
        eventRegistrationRepository.deleteAll();
        propertyRepository.deleteAll();
        vehicleRepository.deleteAll();
        userRepository.deleteAll();

        UserEntity partner = saveUser("+237690000101", "Partenaire Immo/Auto", UserRole.PARTNER);
        UserEntity otherPartner = saveUser("+237690000102", "Autre Partenaire", UserRole.PARTNER);
        UserEntity buyer = saveUser("+237690000103", "Acheteur Diaspora", UserRole.BUYER);
        UserEntity admin = saveUser("+237690000104", "Admin Nzountou", UserRole.ADMIN);

        partnerToken = jwtService.generateAccessToken(partner, AuthSurface.WEB_PUBLIC);
        otherPartnerToken = jwtService.generateAccessToken(otherPartner, AuthSurface.WEB_PUBLIC);
        buyerToken = jwtService.generateAccessToken(buyer, AuthSurface.MOBILE);
        adminToken = jwtService.generateAccessToken(admin, AuthSurface.BACKOFFICE);
    }

    private UserEntity saveUser(String phone, String name, UserRole role) {
        UserEntity u = new UserEntity();
        u.setPhoneE164(phone);
        u.setFullName(name);
        u.setRole(role);
        u.setCity("Yaoundé");
        u.setVerified(true);
        u.setActive(true);
        return userRepository.save(u);
    }

    @Test
    void immoAutoOutboxProjectionCommissionHidingAndJ15ExpirationShouldWorkEndToEnd() throws Exception {
        // 1. PARTNER crée une offre IMMO -> statut PENDING, invisible au public avant modération
        MvcResult immoRes = mockMvc.perform(post("/api/v1/immo")
                        .header("Authorization", "Bearer " + partnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.CreatePropertyRequest(
                                ImmoCategory.LAND,
                                "Terrain titré Odza 1000m²",
                                "Terrain plat avec titre foncier individuel, idéal investissement.",
                                "Yaoundé",
                                "Odza",
                                25_000_000L,
                                25_000,
                                1_250_000L,
                                BigDecimal.valueOf(1000),
                                true,
                                null,
                                LandTitleStatus.TF_IN_HAND,
                                true
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.commissionFcfa").value(1_250_000L))
                .andReturn();

        JsonNode immoJson = objectMapper.readTree(immoRes.getResponse().getContentAsString());
        UUID immoId = UUID.fromString(immoJson.get("id").asText());
        String immoRef = immoJson.get("refCode").asText();

        mockMvc.perform(get("/api/v1/immo/" + immoRef)).andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/feed/" + immoRef)).andExpect(status().isNotFound());

        // Anti-BOLA : un autre PARTNER ne peut pas modérer ni modifier
        mockMvc.perform(patch("/api/v1/immo/" + immoId + "/status")
                        .header("Authorization", "Bearer " + otherPartnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.UpdateImmoStatusRequest(ImmoOfferStatus.SOLD))))
                .andExpect(status().isForbidden());

        // 2. ADMIN approuve IMMO -> projection dans feed_db.feed_items
        mockMvc.perform(patch("/api/v1/immo/" + immoId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.UpdateImmoStatusRequest(ImmoOfferStatus.ACTIVE))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // Le public/acheteur voit l'offre MAIS commissionFcfa est masquée (null)
        mockMvc.perform(get("/api/v1/immo/" + immoRef)
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commissionFcfa").value(nullValue()));

        // Le propriétaire voit sa commission
        mockMvc.perform(get("/api/v1/immo/" + immoRef)
                        .header("Authorization", "Bearer " + partnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commissionFcfa").value(1_250_000L));

        // Projection présente dans le fil unifié
        mockMvc.perform(get("/api/v1/feed").param("pillar", "IMMO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].refCode", hasItem(immoRef)))
                .andExpect(jsonPath("$[0].status").value("ACTIVE"));

        assertThat(outboxEventRepository.findAll()).isNotEmpty()
                .allMatch(evt -> evt.getStatus() == OutboxStatus.PUBLISHED);

        // 3. Création AUTO par ADMIN -> ACTIVE directement + masquage commission pour public
        MvcResult autoRes = mockMvc.perform(post("/api/v1/auto")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new AutoDtos.CreateVehicleRequest(
                                AutoCategory.SUV_4X4,
                                "Toyota RAV4 Hybride 2021",
                                "Volant direct d'origine, jamais fait taxi.",
                                "Toyota",
                                "RAV4",
                                (short) 2021,
                                (short) 15,
                                TransmissionType.AUTOMATIC,
                                SteeringSide.LHD_DIRECT,
                                true,
                                true,
                                "Douala",
                                14_500_000L,
                                500_000L
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();
        String autoRef = objectMapper.readTree(autoRes.getResponse().getContentAsString()).get("refCode").asText();

        mockMvc.perform(get("/api/v1/auto/" + autoRef))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commissionFcfa").value(nullValue()))
                .andExpect(jsonPath("$.steering").value("LHD_DIRECT"));

        // 4. Fraîcheur J+15 : expiration automatique IMMO + AUTO + synchronisation dans feed_db
        int expiredCount = freshnessExpirationService.expireAllStale(Instant.now().plus(Duration.ofDays(20)));
        assertThat(expiredCount).isEqualTo(2);

        PropertyEntity expiredImmo = propertyRepository.findByRefCodeIgnoreCase(immoRef).orElseThrow();
        VehicleEntity expiredAuto = vehicleRepository.findByRefCodeIgnoreCase(autoRef).orElseThrow();
        assertThat(expiredImmo.getStatus()).isEqualTo(ImmoOfferStatus.EXPIRED);
        assertThat(expiredAuto.getStatus()).isEqualTo(AutoOfferStatus.EXPIRED);

        mockMvc.perform(get("/api/v1/feed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // HIGH-04 : Un PARTNER ne peut pas réactiver directement une offre EXPIRED
        mockMvc.perform(patch("/api/v1/immo/" + immoId + "/status")
                        .header("Authorization", "Bearer " + partnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.UpdateImmoStatusRequest(ImmoOfferStatus.ACTIVE))))
                .andExpect(status().isForbidden());
    }

    @Test
    void eventsTravelPsFeedAndMediaModulesShouldWorkWithIsolationAndSecurityControls() throws Exception {
        // --- EVENTS : décrémentation atomique + transition FULL + QR ---
        MvcResult evtRes = mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EventsDtos.CreateEventOfferRequest(
                                EventCategory.OUTING_TICKET,
                                "Sortie Lac d'Akak VIP",
                                "Excursion journée complète avec drone et buffet.",
                                "Yaoundé",
                                "Lac d'Akak",
                                Instant.now().plus(Duration.ofDays(10)),
                                25_000L,
                                2
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.seatsRemaining").value(2))
                .andReturn();
        String evtRef = objectMapper.readTree(evtRes.getResponse().getContentAsString()).get("refCode").asText();

        MvcResult regRes = mockMvc.perform(post("/api/v1/events/" + evtRef + "/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EventsDtos.RegisterEventRequest(
                                "Jean Dupont", "+237699887766", (short) 2))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("REQUESTED"))
                .andReturn();
        UUID regId = UUID.fromString(objectMapper.readTree(regRes.getResponse().getContentAsString()).get("id").asText());

        // Plus de places -> 409 CONFLICT
        mockMvc.perform(post("/api/v1/events/" + evtRef + "/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EventsDtos.RegisterEventRequest(
                                "Retardataire", "+237699887700", (short) 1))))
                .andExpect(status().isConflict());

        // Statut événement passé à FULL
        mockMvc.perform(get("/api/v1/events/" + evtRef))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FULL"))
                .andExpect(jsonPath("$.seatsRemaining").value(0));

        // Confirmation admin génère le QR token
        mockMvc.perform(patch("/api/v1/events/registrations/" + regId + "/confirm")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.qrCodeToken").isNotEmpty());

        // HIGH-01 : Annulation restitue les places et repasse FULL -> ACTIVE, puis doublon téléphone bloqué
        mockMvc.perform(patch("/api/v1/events/registrations/" + regId + "/cancel")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(get("/api/v1/events/" + evtRef))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.seatsRemaining").value(2));

        mockMvc.perform(post("/api/v1/events/" + evtRef + "/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EventsDtos.RegisterEventRequest(
                                "Aminata", "+237699112233", (short) 1))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/events/" + evtRef + "/registrations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EventsDtos.RegisterEventRequest(
                                "Aminata Bis", "+237699112233", (short) 1))))
                .andExpect(status().isConflict());

        // --- TRAVEL : création programme + dossier candidat + anti-BOLA ---
        MvcResult trvRes = mockMvc.perform(post("/api/v1/travel")
                        .header("Authorization", "Bearer " + partnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TravelDtos.CreateTravelOfferRequest(
                                ProgramType.STUDY,
                                "Bourse Études Canada 2027",
                                "Accompagnement admission universitaire et visa.",
                                "Canada",
                                "Douala",
                                "Baccalauréat",
                                "Passeport, relevés",
                                450_000L,
                                true
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode trvJson = objectMapper.readTree(trvRes.getResponse().getContentAsString());
        UUID trvId = UUID.fromString(trvJson.get("id").asText());
        String trvRef = trvJson.get("refCode").asText();

        mockMvc.perform(patch("/api/v1/travel/" + trvId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TravelDtos.UpdateTravelStatusRequest(TravelOfferStatus.ACTIVE))))
                .andExpect(status().isOk());

        MvcResult fileRes = mockMvc.perform(post("/api/v1/travel/" + trvRef + "/files")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TravelDtos.CreateTravelFileRequest(
                                "Aminata Kouam", "+237655443322"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.stage").value("INQUIRY"))
                .andReturn();
        UUID fileId = UUID.fromString(objectMapper.readTree(fileRes.getResponse().getContentAsString()).get("id").asText());

        // Anti-BOLA : autre partenaire interdit de lister les dossiers candidats
        mockMvc.perform(get("/api/v1/travel/" + trvId + "/files")
                        .header("Authorization", "Bearer " + otherPartnerToken))
                .andExpect(status().isForbidden());

        // Propriétaire avance le stage du dossier
        mockMvc.perform(patch("/api/v1/travel/files/" + fileId + "/stage")
                        .header("Authorization", "Bearer " + partnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TravelDtos.UpdateTravelFileStageRequest(FileStage.DOCS_PENDING))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stage").value("DOCS_PENDING"));

        // --- P.S. (DYNZ Services) : pack + options + devis serveur ---
        MvcResult psRes = mockMvc.perform(post("/api/v1/ps")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PsDtos.CreateServicePackageRequest(
                                ServiceCategory.COMPANY_FORMATION,
                                "Formalisation SARL Clé en Main",
                                "Création complète RCCM, statuts, NIU et ACF.",
                                "RCCM, Statuts timbrés, NIU, ACF",
                                175_000L,
                                (short) 7,
                                "Douala",
                                List.of(
                                        new PsDtos.CreateOptionInput("Enregistrement fiscal obligatoire", 25_000L, true),
                                        new PsDtos.CreateOptionInput("Identité visuelle & logo", 50_000L, false)
                                )
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.options", hasSize(2)))
                .andReturn();
        JsonNode psJson = objectMapper.readTree(psRes.getResponse().getContentAsString());
        String psRef = psJson.get("refCode").asText();
        UUID optionalId = null;
        for (JsonNode opt : psJson.get("options")) {
            if (!opt.get("mandatory").asBoolean()) {
                optionalId = UUID.fromString(opt.get("id").asText());
            }
        }
        assertThat(optionalId).isNotNull();

        // Devis incluant l'option obligatoire (25k) + option choisie (50k) + base (175k) = 250k
        mockMvc.perform(post("/api/v1/ps/" + psRef + "/quote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PsDtos.CalculateQuoteRequest(List.of(optionalId)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFcfa").value(250_000L))
                .andExpect(jsonPath("$.includedOptions", hasSize(2)));

        // Rejet si option inconnue
        mockMvc.perform(post("/api/v1/ps/" + psRef + "/quote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new PsDtos.CalculateQuoteRequest(List.of(UUID.randomUUID())))))
                .andExpect(status().isBadRequest());

        // --- FEED, Rétention (Favoris, Alertes, Leads, Redirection /r) ---
        MvcResult feedItemRes = mockMvc.perform(get("/api/v1/feed/" + psRef))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode feedItemJson = objectMapper.readTree(feedItemRes.getResponse().getContentAsString());
        UUID feedItemId = UUID.fromString(feedItemJson.get("id").asText());
        String psSlug = feedItemJson.get("slug").asText();

        mockMvc.perform(post("/api/v1/feed/" + psRef + "/wa-click"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.waClicks").value(1));

        mockMvc.perform(get("/r/" + psRef))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "/catalogue/ps/" + psSlug));

        mockMvc.perform(post("/api/v1/favorites")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new FeedDtos.FavoriteRequest(feedItemId))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.refCode").value(psRef));

        mockMvc.perform(post("/api/v1/alerts")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new FeedDtos.AlertRequest(
                                PillarCode.PS, "Douala", 300_000L, "SARL", AlertChannel.WHATSAPP))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/feed/" + psRef + "/report-unavailable")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new FeedDtos.ReportUnavailableRequest(
                                "+237690000103", "Plus disponible selon le secrétariat"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reportedUnavailable").value(true));

        mockMvc.perform(delete("/api/v1/favorites/" + feedItemId)
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isNoContent());

        // --- MEDIA : Presign Zero-Trust (ownership + quarantaine PENDING -> CLEAN) + doublon perceptuel ---
        String sameHash = "a".repeat(64);

        // CRITICAL-01 Anti-BOLA : un autre PARTNER ne peut pas attacher de média à trvId ni sur une entité inexistante
        mockMvc.perform(post("/api/v1/media/presign")
                        .header("Authorization", "Bearer " + otherPartnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.PresignRequest(
                                ServiceDomain.TRAVEL, trvId, AssetKind.IMAGE, VisibilityLevel.PUBLIC,
                                "pirate.webp", "image/webp", true, (short) 0, sameHash))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/media/presign")
                        .header("Authorization", "Bearer " + otherPartnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.PresignRequest(
                                ServiceDomain.TRAVEL, UUID.randomUUID(), AssetKind.IMAGE, VisibilityLevel.PUBLIC,
                                "ghost.webp", "image/webp", true, (short) 0, sameHash))))
                .andExpect(status().isNotFound());

        MvcResult assetRes = mockMvc.perform(post("/api/v1/media/presign")
                        .header("Authorization", "Bearer " + partnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.PresignRequest(
                                ServiceDomain.TRAVEL, trvId, AssetKind.IMAGE, VisibilityLevel.PUBLIC,
                                "flyer.webp", "image/webp", true, (short) 0, sameHash))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID assetId = UUID.fromString(objectMapper.readTree(assetRes.getResponse().getContentAsString()).get("assetId").asText());

        // Seconde offre réellement possédée par otherPartner pour tester la détection de doublon perceptuel
        MvcResult otherTrvRes = mockMvc.perform(post("/api/v1/travel")
                        .header("Authorization", "Bearer " + otherPartnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TravelDtos.CreateTravelOfferRequest(
                                ProgramType.STUDY,
                                "Programme Concurrent",
                                "Offre concurrente pour test anti-doublon.",
                                "France",
                                "Yaoundé",
                                "Master",
                                "Passeport",
                                300_000L,
                                false
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID otherTrvId = UUID.fromString(objectMapper.readTree(otherTrvRes.getResponse().getContentAsString()).get("id").asText());

        mockMvc.perform(post("/api/v1/media/presign")
                        .header("Authorization", "Bearer " + otherPartnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.PresignRequest(
                                ServiceDomain.TRAVEL, otherTrvId, AssetKind.IMAGE, VisibilityLevel.PUBLIC,
                                "copie.webp", "image/webp", true, (short) 0, sameHash))))
                .andExpect(status().isCreated());

        // Tant que le scan est PENDING, l'asset est en quarantaine (0 visible publiquement)
        mockMvc.perform(get("/api/v1/media/assets/TRAVEL/" + trvId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Après passage au statut CLEAN par ADMIN, l'asset devient public
        mockMvc.perform(patch("/api/v1/media/assets/" + assetId + "/scan")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.ScanUpdateRequest(
                                cm.nzountou.global.modules.media.ScanStatus.CLEAN, "thumb/" + assetId + ".webp"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scanStatus").value("CLEAN"));

        mockMvc.perform(get("/api/v1/media/assets/TRAVEL/" + trvId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        mockMvc.perform(get("/api/v1/media/duplicates")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/media/duplicates")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].similarityScore").value(100));
    }
}
