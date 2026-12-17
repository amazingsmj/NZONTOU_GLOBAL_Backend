package cm.nzountou.global;

import cm.nzountou.global.modules.auto.AutoCategory;
import cm.nzountou.global.modules.auto.AutoOfferStatus;
import cm.nzountou.global.modules.auto.SteeringSide;
import cm.nzountou.global.modules.auto.TransmissionType;
import cm.nzountou.global.modules.events.EventCategory;
import cm.nzountou.global.modules.events.EventOfferStatus;
import cm.nzountou.global.modules.events.RegistrationStatus;
import cm.nzountou.global.modules.feed.AlertChannel;
import cm.nzountou.global.modules.feed.ContactStage;
import cm.nzountou.global.modules.feed.ItemStatus;
import cm.nzountou.global.modules.feed.PillarCode;
import cm.nzountou.global.modules.iam.AuthSurface;
import cm.nzountou.global.modules.iam.UserRole;
import cm.nzountou.global.modules.immo.ImmoCategory;
import cm.nzountou.global.modules.immo.ImmoOfferStatus;
import cm.nzountou.global.modules.immo.LandTitleStatus;
import cm.nzountou.global.modules.media.AssetKind;
import cm.nzountou.global.modules.media.ScanStatus;
import cm.nzountou.global.modules.media.ServiceDomain;
import cm.nzountou.global.modules.media.VisibilityLevel;
import cm.nzountou.global.modules.outbox.OutboxStatus;
import cm.nzountou.global.modules.ps.PsOfferStatus;
import cm.nzountou.global.modules.ps.ServiceCategory;
import cm.nzountou.global.modules.travel.FileStage;
import cm.nzountou.global.modules.travel.ProgramType;
import cm.nzountou.global.modules.travel.TravelOfferStatus;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class SchemaMigrationConsistencyTest {

    private static final Map<String, String> MIGRATION_TO_SCHEMA = new LinkedHashMap<>();

    static {
        MIGRATION_TO_SCHEMA.put("V1__iam_db.sql", "01_iam_db.sql");
        MIGRATION_TO_SCHEMA.put("V2__media_db.sql", "02_media_db.sql");
        MIGRATION_TO_SCHEMA.put("V3__feed_db.sql", "03_feed_db.sql");
        MIGRATION_TO_SCHEMA.put("V4__immo_db.sql", "04_immo_db.sql");
        MIGRATION_TO_SCHEMA.put("V5__auto_db.sql", "05_auto_db.sql");
        MIGRATION_TO_SCHEMA.put("V6__events_db.sql", "06_events_db.sql");
        MIGRATION_TO_SCHEMA.put("V7__travel_db.sql", "07_travel_db.sql");
        MIGRATION_TO_SCHEMA.put("V8__ps_db.sql", "08_ps_db.sql");
    }

    @Test
    void flywayV1ThroughV8ShouldStayInSyncWithSchemasDirectoryAndRespectOptionAInvariants() throws Exception {
        Path schemasDir = Path.of("..", "schemas");
        if (!Files.exists(schemasDir)) {
            schemasDir = Path.of("schemas");
        }
        boolean hasSchemasDir = Files.isDirectory(schemasDir);

        Pattern crossSchemaRefPattern = Pattern.compile("REFERENCES\\s+([a-z_]+)\\.", Pattern.CASE_INSENSITIVE);
        int totalTables = 0;

        for (var entry : MIGRATION_TO_SCHEMA.entrySet()) {
            String migrationSql = new ClassPathResource("db/migration/" + entry.getKey())
                    .getContentAsString(StandardCharsets.UTF_8);
            if (hasSchemasDir) {
                String sourceSql = Files.readString(schemasDir.resolve(entry.getValue()), StandardCharsets.UTF_8)
                        .replace("BEGIN;\n\n", "")
                        .replace("\n\nCOMMIT;\n", "\n")
                        .replace("\n\nCOMMIT;", "");

                assertThat(migrationSql.trim())
                        .as("Sync between %s and schemas/%s", entry.getKey(), entry.getValue())
                        .isEqualTo(sourceSql.trim());
            }

            long opens = migrationSql.chars().filter(c -> c == '(').count();
            long closes = migrationSql.chars().filter(c -> c == ')').count();
            assertThat(opens).as("Balanced parens in %s", entry.getKey()).isEqualTo(closes);

            // Invariant Option A : zéro JSONB
            assertThat(migrationSql.toUpperCase()).as("No JSONB in %s", entry.getKey()).doesNotContain("JSONB");

            // Invariant Option A : zéro FK inter-schémas (toutes les REFERENCES pointent vers le schéma du fichier)
            String expectedSchema = entry.getValue().substring(3, entry.getValue().length() - 4); // ex: iam_db
            Matcher fkMatcher = crossSchemaRefPattern.matcher(migrationSql);
            while (fkMatcher.find()) {
                assertThat(fkMatcher.group(1))
                        .as("FK in %s must stay within %s", entry.getKey(), expectedSchema)
                        .isEqualTo(expectedSchema);
            }

            Matcher tableMatcher = Pattern.compile("CREATE TABLE IF NOT EXISTS " + expectedSchema + "\\.").matcher(migrationSql);
            while (tableMatcher.find()) {
                totalTables++;
            }
        }

        assertThat(totalTables).isEqualTo(16);

        String v9 = new ClassPathResource("db/migration/V9__outbox_events.sql")
                .getContentAsString(StandardCharsets.UTF_8);
        assertThat(v9).contains("CREATE TABLE IF NOT EXISTS outbox_db.outbox_events");
        assertThat(v9).contains("CREATE TYPE outbox_db.outbox_status");
    }

    @Test
    void allSixteenTablesShouldExistInMigrations() throws Exception {
        String allSql = loadAllMigrations();
        List<String> expectedTables = List.of(
                "iam_db.users", "iam_db.user_sessions",
                "media_db.media_assets", "media_db.duplicate_flags",
                "feed_db.feed_items", "feed_db.favorites", "feed_db.alerts", "feed_db.contact_leads",
                "immo_db.properties",
                "auto_db.vehicles",
                "events_db.event_offers", "events_db.event_registrations",
                "travel_db.travel_offers", "travel_db.travel_files",
                "ps_db.service_packages", "ps_db.service_options",
                "outbox_db.outbox_events"
        );
        for (String table : expectedTables) {
            assertThat(allSql).contains("CREATE TABLE IF NOT EXISTS " + table);
        }
    }

    @Test
    void allTwentySixJavaEnumsShouldMatchFlywaySqlEnumsExactly() throws Exception {
        String allSql = loadAllMigrations();

        Map<String, Enum<?>[]> enumMapping = new LinkedHashMap<>();
        enumMapping.put("iam_db.user_role", UserRole.values());
        enumMapping.put("iam_db.auth_surface", AuthSurface.values());
        enumMapping.put("media_db.service_domain", ServiceDomain.values());
        enumMapping.put("media_db.asset_kind", AssetKind.values());
        enumMapping.put("media_db.scan_status", ScanStatus.values());
        enumMapping.put("media_db.visibility_level", VisibilityLevel.values());
        enumMapping.put("feed_db.pillar_code", PillarCode.values());
        enumMapping.put("feed_db.item_status", ItemStatus.values());
        enumMapping.put("feed_db.alert_channel", AlertChannel.values());
        enumMapping.put("feed_db.contact_stage", ContactStage.values());
        enumMapping.put("immo_db.immo_category", ImmoCategory.values());
        enumMapping.put("immo_db.land_title_status", LandTitleStatus.values());
        enumMapping.put("immo_db.offer_status", ImmoOfferStatus.values());
        enumMapping.put("auto_db.auto_category", AutoCategory.values());
        enumMapping.put("auto_db.transmission_type", TransmissionType.values());
        enumMapping.put("auto_db.steering_side", SteeringSide.values());
        enumMapping.put("auto_db.offer_status", AutoOfferStatus.values());
        enumMapping.put("events_db.event_category", EventCategory.values());
        enumMapping.put("events_db.offer_status", EventOfferStatus.values());
        enumMapping.put("events_db.registration_status", RegistrationStatus.values());
        enumMapping.put("travel_db.program_type", ProgramType.values());
        enumMapping.put("travel_db.offer_status", TravelOfferStatus.values());
        enumMapping.put("travel_db.file_stage", FileStage.values());
        enumMapping.put("ps_db.service_category", ServiceCategory.values());
        enumMapping.put("ps_db.offer_status", PsOfferStatus.values());
        enumMapping.put("outbox_db.outbox_status", OutboxStatus.values());

        assertThat(enumMapping).hasSize(26);

        for (var entry : enumMapping.entrySet()) {
            String sqlType = entry.getKey();
            Pattern p = Pattern.compile(
                    "CREATE TYPE " + Pattern.quote(sqlType) + " AS ENUM\\s*\\((.*?)\\);",
                    Pattern.DOTALL
            );
            Matcher m = p.matcher(allSql);
            assertThat(m.find()).as("SQL ENUM %s exists", sqlType).isTrue();
            List<String> sqlValues = Arrays.stream(m.group(1).split(","))
                    .map(s -> s.replace("'", "").trim())
                    .filter(s -> !s.isEmpty())
                    .toList();
            List<String> javaValues = Arrays.stream(entry.getValue())
                    .map(Enum::name)
                    .toList();
            assertThat(javaValues).as("Values for %s", sqlType).containsExactlyElementsOf(sqlValues);
        }
    }

    private String loadAllMigrations() throws Exception {
        StringBuilder sb = new StringBuilder();
        for (String file : MIGRATION_TO_SCHEMA.keySet()) {
            sb.append(new ClassPathResource("db/migration/" + file).getContentAsString(StandardCharsets.UTF_8)).append('\n');
        }
        sb.append(new ClassPathResource("db/migration/V9__outbox_events.sql").getContentAsString(StandardCharsets.UTF_8));
        return sb.toString();
    }
}
