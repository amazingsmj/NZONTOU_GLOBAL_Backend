package cm.nzountou.global;

import cm.nzountou.global.common.CryptoUtils;
import cm.nzountou.global.config.NzountouProperties;
import cm.nzountou.global.modules.events.EventCategory;
import cm.nzountou.global.modules.events.EventsDtos;
import cm.nzountou.global.modules.feed.FeedItemRepository;
import cm.nzountou.global.modules.iam.AuthSurface;
import cm.nzountou.global.modules.iam.JwtService;
import cm.nzountou.global.modules.iam.OtpStoreConfig;
import cm.nzountou.global.modules.iam.UserEntity;
import cm.nzountou.global.modules.iam.UserRepository;
import cm.nzountou.global.modules.iam.UserRole;
import cm.nzountou.global.modules.immo.ImmoCategory;
import cm.nzountou.global.modules.immo.ImmoDtos;
import cm.nzountou.global.modules.immo.ImmoOfferStatus;
import cm.nzountou.global.modules.immo.LandTitleStatus;
import cm.nzountou.global.modules.immo.PropertyRepository;
import cm.nzountou.global.modules.media.AssetKind;
import cm.nzountou.global.modules.media.DuplicateFlagRepository;
import cm.nzountou.global.modules.media.MediaAssetRepository;
import cm.nzountou.global.modules.media.MediaDtos;
import cm.nzountou.global.modules.media.ScanStatus;
import cm.nzountou.global.modules.media.ServiceDomain;
import cm.nzountou.global.modules.media.VisibilityLevel;
import cm.nzountou.global.modules.outbox.InMemoryOutboxStreamPublisher;
import cm.nzountou.global.modules.outbox.OutboxConfig;
import cm.nzountou.global.modules.outbox.OutboxEventEntity;
import cm.nzountou.global.modules.outbox.OutboxEventRepository;
import cm.nzountou.global.modules.outbox.OutboxPublisher;
import cm.nzountou.global.modules.outbox.OutboxRelayService;
import cm.nzountou.global.modules.outbox.OutboxStatus;
import cm.nzountou.global.modules.outbox.OfferFeedProjectionEvent;
import cm.nzountou.global.modules.travel.ProgramType;
import cm.nzountou.global.modules.travel.TravelDtos;
import cm.nzountou.global.modules.travel.TravelOfferStatus;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase2ProductionReadinessTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private JwtService jwtService;
    @Autowired private UserRepository userRepository;
    @Autowired private PropertyRepository propertyRepository;
    @Autowired private FeedItemRepository feedItemRepository;
    @Autowired private MediaAssetRepository mediaAssetRepository;
    @Autowired private DuplicateFlagRepository duplicateFlagRepository;
    @Autowired private NzountouProperties properties;
    @Autowired private OutboxEventRepository outboxEventRepository;
    @Autowired private OutboxRelayService outboxRelayService;
    @Autowired private InMemoryOutboxStreamPublisher streamPublisher;

    private String partnerToken;
    private String adminToken;

    @BeforeEach
    void setup() {
        feedItemRepository.deleteAll();
        outboxEventRepository.deleteAll();
        duplicateFlagRepository.deleteAll();
        mediaAssetRepository.deleteAll();
        propertyRepository.deleteAll();
        userRepository.deleteAll();
        streamPublisher.clear();

        UserEntity partner = new UserEntity();
        partner.setPhoneE164("+237690000201");
        partner.setFullName("Partenaire Phase 2");
        partner.setRole(UserRole.PARTNER);
        partner.setCity("Yaoundé");
        partner.setVerified(true);
        partner.setActive(true);
        partner = userRepository.save(partner);

        UserEntity admin = new UserEntity();
        admin.setPhoneE164("+237690000202");
        admin.setFullName("Admin Phase 2");
        admin.setRole(UserRole.ADMIN);
        admin.setCity("Douala");
        admin.setVerified(true);
        admin.setActive(true);
        admin = userRepository.save(admin);

        partnerToken = jwtService.generateAccessToken(partner, AuthSurface.WEB_PUBLIC);
        adminToken = jwtService.generateAccessToken(admin, AuthSurface.BACKOFFICE);
    }

    @Test
    void outboxRelayShouldRouteStreamsByPriorityAndRetryPendingOnFailure() throws Exception {
        // Simuler une panne temporaire du stream publisher
        streamPublisher.setFailNextPublish(true);

        MvcResult evtRes = mockMvc.perform(post("/api/v1/events")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new EventsDtos.CreateEventOfferRequest(
                                EventCategory.PHOTO,
                                "Shooting Mariage VIP",
                                "Pack photo + drone 4K.",
                                "Douala",
                                "Bonapriso",
                                Instant.now().plus(Duration.ofDays(5)),
                                150_000L,
                                5
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String evtRef = objectMapper.readTree(evtRes.getResponse().getContentAsString()).get("refCode").asText();

        // L'entrée Outbox est restée PENDING et aucune projection/stream n'a encore abouti
        assertThat(outboxEventRepository.findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING)).hasSize(1);
        assertThat(streamPublisher.getRecords()).isEmpty();
        mockMvc.perform(get("/api/v1/feed/" + evtRef)).andExpect(status().isNotFound());

        // Reprise asynchrone (cron OutboxRelayService)
        int relayed = outboxRelayService.relayPendingEvents();
        assertThat(relayed).isEqualTo(1);
        assertThat(outboxEventRepository.findTop50ByStatusOrderByCreatedAtAsc(OutboxStatus.PENDING)).isEmpty();
        assertThat(streamPublisher.getRecords()).hasSize(1);
        assertThat(streamPublisher.getRecords().get(0).streamKey()).isEqualTo("nzountou:stream:p0");

        mockMvc.perform(get("/api/v1/feed/" + evtRef))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pillar").value("EVENTS"));
    }

    @Test
    void mediaWhitelistCoverUrlSyncAndOwnerVisibilityShouldWorkEndToEnd() throws Exception {
        MvcResult immoRes = mockMvc.perform(post("/api/v1/immo")
                        .header("Authorization", "Bearer " + partnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.CreatePropertyRequest(
                                ImmoCategory.VILLA,
                                "Villa Moderne Bastos",
                                "Villa 5 chambres avec piscine et groupe électrogène.",
                                "Yaoundé",
                                "Bastos",
                                120_000_000L,
                                null,
                                2_000_000L,
                                BigDecimal.valueOf(600),
                                false,
                                null,
                                LandTitleStatus.TF_IN_HAND,
                                true
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        JsonNode immoJson = objectMapper.readTree(immoRes.getResponse().getContentAsString());
        UUID immoId = UUID.fromString(immoJson.get("id").asText());
        String immoRef = immoJson.get("refCode").asText();

        mockMvc.perform(patch("/api/v1/immo/" + immoId + "/status")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.UpdateImmoStatusRequest(ImmoOfferStatus.ACTIVE))))
                .andExpect(status().isOk());

        // MIME dangereux (SVG / HTML) ou extension trompeuse refusés (MEDIUM-01 / MEDIUM-05)
        mockMvc.perform(post("/api/v1/media/presign")
                        .header("Authorization", "Bearer " + partnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.PresignRequest(
                                ServiceDomain.IMMO, immoId, AssetKind.IMAGE, VisibilityLevel.PUBLIC,
                                "xss.svg", "image/svg+xml", true, (short) 0, null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_MEDIA_TYPE"));

        mockMvc.perform(post("/api/v1/media/presign")
                        .header("Authorization", "Bearer " + partnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.PresignRequest(
                                ServiceDomain.IMMO, immoId, AssetKind.IMAGE, VisibilityLevel.PUBLIC,
                                "spoofed.svg", "image/webp", true, (short) 0, null))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_MEDIA_TYPE"));

        // Upload légitime WebP couverture -> PENDING visible par le propriétaire mais pas publiquement
        MvcResult assetRes = mockMvc.perform(post("/api/v1/media/presign")
                        .header("Authorization", "Bearer " + partnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.PresignRequest(
                                ServiceDomain.IMMO, immoId, AssetKind.IMAGE, VisibilityLevel.PUBLIC,
                                "villa.webp", "image/webp", true, (short) 0, null))))
                .andExpect(status().isCreated())
                .andReturn();
        UUID assetId = UUID.fromString(objectMapper.readTree(assetRes.getResponse().getContentAsString()).get("assetId").asText());

        mockMvc.perform(get("/api/v1/media/assets/IMMO/" + immoId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        mockMvc.perform(get("/api/v1/media/assets/IMMO/" + immoId)
                        .header("Authorization", "Bearer " + partnerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)));

        // Passage CLEAN -> propage coverUrl via Outbox P2 vers feed_items
        mockMvc.perform(patch("/api/v1/media/assets/" + assetId + "/scan")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.ScanUpdateRequest(
                                ScanStatus.CLEAN, "thumb/villa-bastos.webp"))))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/feed/" + immoRef))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coverUrl").value("thumb/villa-bastos.webp"));

        assertThat(streamPublisher.getRecords())
                .anyMatch(r -> "nzountou:stream:p2".equals(r.streamKey()) && "MediaCoverUpdated".equals(r.eventType()));

        // Si le média devient INFECTED, isCover est retiré et coverUrl effacé du feed
        mockMvc.perform(patch("/api/v1/media/assets/" + assetId + "/scan")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.ScanUpdateRequest(
                                ScanStatus.INFECTED, null))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isCover").value(false));

        mockMvc.perform(get("/api/v1/feed/" + immoRef))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coverUrl").value(nullValue()));
    }

    @Test
    void inputValidationsAndProdFailClosedGuardsShouldEnforceStrictBoundaries() throws Exception {
        // LOW-01 : areaSqm avec > 2 décimales -> 400
        mockMvc.perform(post("/api/v1/immo")
                        .header("Authorization", "Bearer " + partnerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.CreatePropertyRequest(
                                ImmoCategory.LAND,
                                "Terrain Test",
                                "Description test.",
                                "Yaoundé",
                                "Odza",
                                5_000_000L,
                                10_000,
                                0L,
                                new BigDecimal("500.123"),
                                false,
                                null,
                                LandTitleStatus.TF_IN_HAND,
                                true
                        ))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        // LOW-01 : format E.164 obligatoire sur dossier Travel
        MvcResult trvRes = mockMvc.perform(post("/api/v1/travel")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TravelDtos.CreateTravelOfferRequest(
                                ProgramType.VISA,
                                "Visa Affaires",
                                "Assistance dossier.",
                                "France",
                                "Yaoundé",
                                null,
                                null,
                                200_000L,
                                false
                        ))))
                .andExpect(status().isCreated())
                .andReturn();
        String trvRef = objectMapper.readTree(trvRes.getResponse().getContentAsString()).get("refCode").asText();

        mockMvc.perform(post("/api/v1/travel/" + trvRef + "/files")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TravelDtos.CreateTravelFileRequest(
                                "Candidat Test", "0699887766"))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));

        // MEDIUM-03 : fail-closed sans Redis hors profil dev/test
        @SuppressWarnings("unchecked")
        ObjectProvider<StringRedisTemplate> emptyProvider = mock(ObjectProvider.class);
        when(emptyProvider.getIfAvailable()).thenReturn(null);
        MockEnvironment noProfileEnv = new MockEnvironment();

        OtpStoreConfig otpStoreConfig = new OtpStoreConfig();
        OutboxConfig outboxConfig = new OutboxConfig();
        assertThatThrownBy(() -> otpStoreConfig.otpStore(emptyProvider, noProfileEnv))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> outboxConfig.outboxStreamPublisher(emptyProvider, noProfileEnv))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void poisonPillOutboxEventShouldBeMarkedFailedWithoutBlockingValidEvents() {
        OutboxEventEntity broken = new OutboxEventEntity();
        broken.setAggregateDomain("IMMO");
        broken.setAggregateId(UUID.randomUUID());
        broken.setEventType("OfferCreated");
        broken.setPayloadJson("{corrupted-json");
        broken.setStatus(OutboxStatus.PENDING);
        broken = outboxEventRepository.save(broken);

        UUID validId = UUID.randomUUID();
        OfferFeedProjectionEvent validProjection = new OfferFeedProjectionEvent(
                validId,
                "IMMO",
                "NG-IMMO-VALID1",
                "terrain-valide-ng-immo-valid1",
                UUID.randomUUID(),
                "Terrain Valide",
                "Résumé valide",
                10_000_000L,
                "Yaoundé",
                "Odza",
                null,
                "ACTIVE",
                Instant.now().plus(Duration.ofDays(15))
        );
        OutboxEventEntity valid = new OutboxEventEntity();
        valid.setAggregateDomain("IMMO");
        valid.setAggregateId(validId);
        valid.setEventType("OfferCreated");
        try {
            valid.setPayloadJson(objectMapper.writeValueAsString(validProjection));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
        valid.setStatus(OutboxStatus.PENDING);
        valid = outboxEventRepository.save(valid);

        int relayed = outboxRelayService.relayPendingEvents();
        assertThat(relayed).isEqualTo(1);
        assertThat(outboxEventRepository.findById(broken.getId()).orElseThrow().getStatus()).isEqualTo(OutboxStatus.FAILED);
        assertThat(outboxEventRepository.findById(valid.getId()).orElseThrow().getStatus()).isEqualTo(OutboxStatus.PUBLISHED);
        assertThat(feedItemRepository.findById(validId)).isPresent();
    }

    @Test
    void workerMediaUploadAndSignedHmacWebhookShouldWorkEndToEnd() throws Exception {
        // Créer deux biens IMMO actifs
        MvcResult r1 = mockMvc.perform(post("/api/v1/immo")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.CreatePropertyRequest(
                                ImmoCategory.VILLA, "Villa Worker 1", "Desc 1", "Yaoundé", "Bastos",
                                80_000_000L, null, 0L, BigDecimal.valueOf(500), false, null, LandTitleStatus.TF_IN_HAND, true))))
                .andExpect(status().isCreated()).andReturn();
        JsonNode p1 = objectMapper.readTree(r1.getResponse().getContentAsString());
        UUID id1 = UUID.fromString(p1.get("id").asText());
        String ref1 = p1.get("refCode").asText();

        MvcResult r2 = mockMvc.perform(post("/api/v1/immo")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ImmoDtos.CreatePropertyRequest(
                                ImmoCategory.VILLA, "Villa Worker 2", "Desc 2", "Yaoundé", "Odza",
                                60_000_000L, null, 0L, BigDecimal.valueOf(450), false, null, LandTitleStatus.TF_IN_HAND, true))))
                .andExpect(status().isCreated()).andReturn();
        UUID id2 = UUID.fromString(objectMapper.readTree(r2.getResponse().getContentAsString()).get("id").asText());

        // Presign + confirmation upload vers Outbox P2
        MvcResult a1 = mockMvc.perform(post("/api/v1/media/presign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.PresignRequest(
                                ServiceDomain.IMMO, id1, AssetKind.IMAGE, VisibilityLevel.PUBLIC,
                                "v1.jpg", "image/jpeg", true, (short) 0, null))))
                .andExpect(status().isCreated()).andReturn();
        UUID assetId1 = UUID.fromString(objectMapper.readTree(a1.getResponse().getContentAsString()).get("assetId").asText());

        MvcResult a2 = mockMvc.perform(post("/api/v1/media/presign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.PresignRequest(
                                ServiceDomain.IMMO, id2, AssetKind.IMAGE, VisibilityLevel.PUBLIC,
                                "v2.jpg", "image/jpeg", true, (short) 0, null))))
                .andExpect(status().isCreated()).andReturn();
        UUID assetId2 = UUID.fromString(objectMapper.readTree(a2.getResponse().getContentAsString()).get("assetId").asText());

        mockMvc.perform(post("/api/v1/media/assets/" + assetId1 + "/uploaded")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.scanStatus").value("PENDING"));

        assertThat(streamPublisher.getRecords())
                .anyMatch(rec -> "nzountou:stream:p2".equals(rec.streamKey())
                        && "MediaScanRequested".equals(rec.eventType())
                        && assetId1.equals(rec.aggregateId()));

        // Rejet signature invalide, timestamp expiré et nonce rejoué
        String workerHash = "b".repeat(64);
        String body1 = objectMapper.writeValueAsString(new MediaDtos.WorkerScanCallbackRequest(
                assetId1, ScanStatus.CLEAN, "thumb/v1.webp", workerHash));
        String nowTs = String.valueOf(Instant.now().getEpochSecond());
        String nonce1 = "nonce_worker_test_0001";

        mockMvc.perform(post("/api/v1/webhooks/workers/media-scan")
                        .header("X-Worker-Timestamp", nowTs)
                        .header("X-Worker-Nonce", nonce1)
                        .header("X-Worker-Signature", "sha256=" + "0".repeat(64))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body1))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_WORKER_SIGNATURE"));

        String expiredTs = String.valueOf(Instant.now().minusSeconds(600).getEpochSecond());
        String expiredNonce = "nonce_worker_test_expired_01";
        String expiredSig = "sha256=" + CryptoUtils.hmacSha256Hex(
                properties.getSecurity().getWorkerHmacSecret(), expiredTs + "." + expiredNonce + "." + body1);
        mockMvc.perform(post("/api/v1/webhooks/workers/media-scan")
                        .header("X-Worker-Timestamp", expiredTs)
                        .header("X-Worker-Nonce", expiredNonce)
                        .header("X-Worker-Signature", expiredSig)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body1))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("EXPIRED_WORKER_SIGNATURE"));

        // Callback HMAC valide pour asset1 -> CLEAN + cover_url propagé dans feed_items
        String validSig1 = "sha256=" + CryptoUtils.hmacSha256Hex(
                properties.getSecurity().getWorkerHmacSecret(), nowTs + "." + nonce1 + "." + body1);
        mockMvc.perform(post("/api/v1/webhooks/workers/media-scan")
                        .header("X-Worker-Timestamp", nowTs)
                        .header("X-Worker-Nonce", nonce1)
                        .header("X-Worker-Signature", validSig1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scanStatus").value("CLEAN"))
                .andExpect(jsonPath("$.thumbKey").value("thumb/v1.webp"));

        // Rejeu strictement bloqué avec le même nonce
        mockMvc.perform(post("/api/v1/webhooks/workers/media-scan")
                        .header("X-Worker-Timestamp", nowTs)
                        .header("X-Worker-Nonce", nonce1)
                        .header("X-Worker-Signature", validSig1)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body1))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("WORKER_NONCE_REUSED"));

        // Re-notification /uploaded sur un média déjà CLEAN rejetée
        mockMvc.perform(post("/api/v1/media/assets/" + assetId1 + "/uploaded")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ALREADY_SCANNED"));

        mockMvc.perform(get("/api/v1/feed/" + ref1))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.coverUrl").value("thumb/v1.webp"));

        // Callback HMAC valide pour asset2 avec même dHash -> déclenche DuplicateFlagEntity
        String nonce2 = "nonce_worker_test_0002";
        String body2 = objectMapper.writeValueAsString(new MediaDtos.WorkerScanCallbackRequest(
                assetId2, ScanStatus.CLEAN, "thumb/v2.webp", workerHash));
        String validSig2 = "sha256=" + CryptoUtils.hmacSha256Hex(
                properties.getSecurity().getWorkerHmacSecret(), nowTs + "." + nonce2 + "." + body2);
        mockMvc.perform(post("/api/v1/webhooks/workers/media-scan")
                        .header("X-Worker-Timestamp", nowTs)
                        .header("X-Worker-Nonce", nonce2)
                        .header("X-Worker-Signature", validSig2)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body2))
                .andExpect(status().isOk());

        assertThat(duplicateFlagRepository.findByResolvedAtIsNull()).hasSize(1);

        // Transition INFECTED -> CLEAN strictement interdite (immuabilité quarantaine)
        MvcResult a3 = mockMvc.perform(post("/api/v1/media/presign")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new MediaDtos.PresignRequest(
                                ServiceDomain.IMMO, id2, AssetKind.PDF, VisibilityLevel.PRIVATE_VAULT,
                                "malicious.pdf", "application/pdf", false, (short) 1, null))))
                .andExpect(status().isCreated()).andReturn();
        UUID assetId3 = UUID.fromString(objectMapper.readTree(a3.getResponse().getContentAsString()).get("assetId").asText());

        String nonce3 = "nonce_worker_test_0003";
        String body3Infected = objectMapper.writeValueAsString(new MediaDtos.WorkerScanCallbackRequest(
                assetId3, ScanStatus.INFECTED, null, null));
        String sig3Infected = "sha256=" + CryptoUtils.hmacSha256Hex(
                properties.getSecurity().getWorkerHmacSecret(), nowTs + "." + nonce3 + "." + body3Infected);
        mockMvc.perform(post("/api/v1/webhooks/workers/media-scan")
                        .header("X-Worker-Timestamp", nowTs)
                        .header("X-Worker-Nonce", nonce3)
                        .header("X-Worker-Signature", sig3Infected)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body3Infected))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scanStatus").value("INFECTED"));

        String nonce4 = "nonce_worker_test_0004";
        String body3Clean = objectMapper.writeValueAsString(new MediaDtos.WorkerScanCallbackRequest(
                assetId3, ScanStatus.CLEAN, "thumb/v3.webp", null));
        String sig3Clean = "sha256=" + CryptoUtils.hmacSha256Hex(
                properties.getSecurity().getWorkerHmacSecret(), nowTs + "." + nonce4 + "." + body3Clean);
        mockMvc.perform(post("/api/v1/webhooks/workers/media-scan")
                        .header("X-Worker-Timestamp", nowTs)
                        .header("X-Worker-Nonce", nonce4)
                        .header("X-Worker-Signature", sig3Clean)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body3Clean))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("MEDIA_INFECTED_IMMUTABLE"));
    }
}
