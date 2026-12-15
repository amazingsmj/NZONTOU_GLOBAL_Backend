package cm.nzountou.global.modules.catalog;

import cm.nzountou.global.domain.enums.AuthSurface;
import cm.nzountou.global.domain.enums.UserRole;
import cm.nzountou.global.modules.auth.JwtService;
import cm.nzountou.global.modules.auth.UserEntity;
import cm.nzountou.global.modules.auth.UserRepository;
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

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CatalogAndRetentionIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private ListingRepository listingRepository;
    @Autowired private FavoriteRepository favoriteRepository;
    @Autowired private AlertRepository alertRepository;
    @Autowired private JwtService jwtService;

    private UserEntity buyer;
    private UserEntity partnerA;
    private UserEntity partnerB;
    private UserEntity admin;

    private String buyerJwt;
    private String partnerAJwt;
    private String partnerBJwt;
    private String adminJwt;

    @BeforeEach
    void setUp() {
        alertRepository.deleteAll();
        favoriteRepository.deleteAll();
        listingRepository.deleteAll();
        userRepository.deleteAll();

        buyer = saveUser("+237670000001", "Acheteur Test", UserRole.BUYER);
        partnerA = saveUser("+237670000002", "PEINTA AUTO", UserRole.PARTNER);
        partnerB = saveUser("+237670000003", "Apporteur B", UserRole.PARTNER);
        admin = saveUser("+237670000004", "Admin Courtiers", UserRole.ADMIN);

        buyerJwt = jwtService.generateAccessToken(buyer, AuthSurface.MOBILE);
        partnerAJwt = jwtService.generateAccessToken(partnerA, AuthSurface.BACKOFFICE);
        partnerBJwt = jwtService.generateAccessToken(partnerB, AuthSurface.BACKOFFICE);
        adminJwt = jwtService.generateAccessToken(admin, AuthSurface.BACKOFFICE);
    }

    private UserEntity saveUser(String phone, String name, UserRole role) {
        UserEntity u = new UserEntity();
        u.setPhoneE164(phone);
        u.setFullName(name);
        u.setRole(role);
        u.setVerified(true);
        u.setActive(true);
        return userRepository.save(u);
    }

    @Test
    void partnerListingCreationShouldForcePendingAndEnforceBolaWhilePublicNeverSeesCommission() throws Exception {
        // BUYER ne peut pas créer d'annonce
        mockMvc.perform(post("/api/v1/listings")
                        .header("Authorization", "Bearer " + buyerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"pillar":"IMMO","subtype":"Villa","title":"Villa test","city":"Yaoundé","neighborhood":"Odza","priceFcfa":45000000}
                                """))
                .andExpect(status().isForbidden());

        // PARTNER soumet une annonce : statut forcément PENDING
        MvcResult partnerCreate = mockMvc.perform(post("/api/v1/listings")
                        .header("Authorization", "Bearer " + partnerAJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "pillar":"IMMO",
                                  "subtype":"Immeuble",
                                  "title":"Immeuble R+2 Odza Titré",
                                  "description":"Revenu locatif mensuel 750 000 FCFA",
                                  "priceFcfa":65000000,
                                  "commissionFcfa":3000000,
                                  "city":"Yaoundé",
                                  "neighborhood":"Odza"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.refCode").isNotEmpty())
                .andExpect(jsonPath("$.slug").isNotEmpty())
                .andReturn();

        JsonNode created = objectMapper.readTree(partnerCreate.getResponse().getContentAsString());
        UUID listingId = UUID.fromString(created.get("id").asText());

        // BOLA : partnerB ne peut pas modifier le bien de partnerA -> 403
        mockMvc.perform(patch("/api/v1/listings/" + listingId + "/status")
                        .header("Authorization", "Bearer " + partnerBJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SOLD\"}"))
                .andExpect(status().isForbidden());

        // PARTNER A ne peut pas auto-approuver son propre bien en ACTIVE, ni contourner la modération via RESERVED/SOLD -> 403
        mockMvc.perform(patch("/api/v1/listings/" + listingId + "/status")
                        .header("Authorization", "Bearer " + partnerAJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/listings/" + listingId + "/status")
                        .header("Authorization", "Bearer " + partnerAJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"RESERVED\"}"))
                .andExpect(status().isForbidden());

        String refCode = created.get("refCode").asText();

        // Un bien PENDING ne doit être ni favoritable ni cliquable publiquement (anti-probing 404)
        mockMvc.perform(post("/api/v1/favorites")
                        .header("Authorization", "Bearer " + buyerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"listingId\":\"" + listingId + "\"}"))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/listings/" + refCode + "/wa-click"))
                .andExpect(status().isNotFound());

        // Le catalogue public ne voit pas encore l'annonce PENDING
        mockMvc.perform(get("/api/v1/listings"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(0)));

        // ADMIN approuve -> ACTIVE
        mockMvc.perform(patch("/api/v1/listings/" + listingId + "/status")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // Recherche publique : trouve l'annonce, et NE DOIT JAMAIS exposer commissionFcfa
        MvcResult pubSearch = mockMvc.perform(get("/api/v1/listings")
                        .param("pillar", "IMMO")
                        .param("city", "Yaoundé")
                        .param("q", "Odza"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)))
                .andExpect(jsonPath("$.items[0].title").value("Immeuble R+2 Odza Titré"))
                .andExpect(jsonPath("$.items[0].commissionFcfa").doesNotExist())
                .andReturn();
        assertThat(pubSearch.getResponse().getContentAsString()).doesNotContain("commissionFcfa");

        // Partage commission masquée même si BUYER tente hideCommission=false + incrément wa_clicks
        mockMvc.perform(get("/api/v1/listings/" + refCode + "/share")
                        .header("Authorization", "Bearer " + buyerJwt)
                        .param("hideCommission", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.commissionHidden").value(true))
                .andExpect(jsonPath("$.shortUrl").value("https://nzountou.cm/r/" + refCode));

        mockMvc.perform(post("/api/v1/listings/" + refCode + "/wa-click"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.waClicks").value(1));
    }

    @Test
    void favoritesShouldDetectPriceDropAndAlertsShouldBeScopedToOwner() throws Exception {
        // Admin crée un véhicule actif à 4 500 000 FCFA
        MvcResult createRes = mockMvc.perform(post("/api/v1/listings")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "pillar":"AUTO",
                                  "subtype":"Spécial Yango",
                                  "title":"Toyota Corolla LHD 2016",
                                  "priceFcfa":4500000,
                                  "commissionFcfa":250000,
                                  "city":"Yaoundé",
                                  "neighborhood":"Bastos"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();

        UUID listingId = UUID.fromString(objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asText());

        // Buyer ajoute en favori
        mockMvc.perform(post("/api/v1/favorites")
                        .header("Authorization", "Bearer " + buyerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"listingId\":\"" + listingId + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.savedPriceFcfa").value(4500000))
                .andExpect(jsonPath("$.priceDropped").value(false));

        // Baisse de prix en BDD à 4 100 000 FCFA -> favoris détecte baisse de -400 000 FCFA
        ListingEntity listing = listingRepository.findById(listingId).orElseThrow();
        listing.setPriceFcfa(4_100_000L);
        listingRepository.save(listing);

        mockMvc.perform(get("/api/v1/favorites")
                        .header("Authorization", "Bearer " + buyerJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].priceDropped").value(true))
                .andExpect(jsonPath("$[0].priceDeltaFcfa").value(-400000));

        // Alertes critères + BOLA sur suppression
        MvcResult alertRes = mockMvc.perform(post("/api/v1/alerts")
                        .header("Authorization", "Bearer " + buyerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"pillar":"IMMO","criteriaJson":{"neighborhood":"Odza","maxBudget":50000000},"channel":"BOTH"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.pillar").value("IMMO"))
                .andReturn();

        String alertId = objectMapper.readTree(alertRes.getResponse().getContentAsString()).get("id").asText();

        mockMvc.perform(delete("/api/v1/alerts/" + alertId)
                        .header("Authorization", "Bearer " + partnerAJwt))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/alerts/" + alertId)
                        .header("Authorization", "Bearer " + buyerJwt))
                .andExpect(status().isNoContent());
    }
}
