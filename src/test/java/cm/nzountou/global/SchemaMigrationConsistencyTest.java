package cm.nzountou.global;

import cm.nzountou.global.domain.enums.AlertChannel;
import cm.nzountou.global.domain.enums.AuthSurface;
import cm.nzountou.global.domain.enums.AvScanStatus;
import cm.nzountou.global.domain.enums.DocumentType;
import cm.nzountou.global.domain.enums.DocumentVisibility;
import cm.nzountou.global.domain.enums.ListingStatus;
import cm.nzountou.global.domain.enums.MediaKind;
import cm.nzountou.global.domain.enums.OcrStatus;
import cm.nzountou.global.domain.enums.OutboxStatus;
import cm.nzountou.global.domain.enums.PaymentMethod;
import cm.nzountou.global.domain.enums.PillarCode;
import cm.nzountou.global.domain.enums.ProcessingStatus;
import cm.nzountou.global.domain.enums.QueuePriority;
import cm.nzountou.global.domain.enums.TransactionKind;
import cm.nzountou.global.domain.enums.TransactionStage;
import cm.nzountou.global.domain.enums.UserRole;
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

    @Test
    void flywayV1ShouldContainAllTablesIntegrityConstraintsAndImmutableAuditTrigger() throws Exception {
        String sql = new ClassPathResource("db/migration/V1__init_schema.sql")
                .getContentAsString(StandardCharsets.UTF_8);

        long opens = sql.chars().filter(c -> c == '(').count();
        long closes = sql.chars().filter(c -> c == ')').count();
        assertThat(opens).isEqualTo(closes);

        List<String> expectedTables = List.of(
                "users", "listings", "media", "documents", "favorites",
                "alerts", "transactions", "outbox_events", "audit_logs", "user_sessions"
        );
        for (String table : expectedTables) {
            assertThat(sql).contains("CREATE TABLE IF NOT EXISTS " + table);
        }

        // Contraintes critiques de sécurité et d'intégrité
        assertThat(sql).contains("uq_users_email_lower");
        assertThat(sql).contains("chk_users_totp_secret");
        assertThat(sql).contains("chk_listings_stock_bounds");
        assertThat(sql).contains("storage_key       TEXT              NOT NULL UNIQUE");
        assertThat(sql).contains("bucket_key          TEXT                NOT NULL UNIQUE");
        assertThat(sql).contains("chk_tx_online_idempotency");
        assertThat(sql).contains("chk_tx_checkin_paid");
        assertThat(sql).contains("chk_sessions_expiry");
        assertThat(sql).contains("trg_audit_logs_immutable");
    }

    @Test
    void rootSchemaSqlShouldStayInSyncWithFlywayV1() throws Exception {
        String v1 = new ClassPathResource("db/migration/V1__init_schema.sql")
                .getContentAsString(StandardCharsets.UTF_8);
        Path rootSchemaPath = Path.of("..", "schema.sql");
        if (!Files.exists(rootSchemaPath)) {
            rootSchemaPath = Path.of("schema.sql");
        }
        assertThat(Files.exists(rootSchemaPath)).isTrue();
        String rootSchema = Files.readString(rootSchemaPath, StandardCharsets.UTF_8)
                .replace("BEGIN;\n\n", "")
                .replace("\n\nCOMMIT;\n", "\n");
        assertThat(rootSchema.trim()).isEqualTo(v1.trim());
    }

    @Test
    void javaDomainEnumsShouldMatchFlywaySqlEnumsExactly() throws Exception {
        String sql = new ClassPathResource("db/migration/V1__init_schema.sql")
                .getContentAsString(StandardCharsets.UTF_8);

        Map<String, Enum<?>[]> enumMapping = new LinkedHashMap<>();
        enumMapping.put("user_role", UserRole.values());
        enumMapping.put("pillar_code", PillarCode.values());
        enumMapping.put("listing_status", ListingStatus.values());
        enumMapping.put("alert_channel", AlertChannel.values());
        enumMapping.put("transaction_kind", TransactionKind.values());
        enumMapping.put("transaction_stage", TransactionStage.values());
        enumMapping.put("payment_method", PaymentMethod.values());
        enumMapping.put("media_kind", MediaKind.values());
        enumMapping.put("processing_status", ProcessingStatus.values());
        enumMapping.put("document_type", DocumentType.values());
        enumMapping.put("document_visibility", DocumentVisibility.values());
        enumMapping.put("av_scan_status", AvScanStatus.values());
        enumMapping.put("ocr_status", OcrStatus.values());
        enumMapping.put("queue_priority", QueuePriority.values());
        enumMapping.put("outbox_status", OutboxStatus.values());
        enumMapping.put("auth_surface", AuthSurface.values());

        for (var entry : enumMapping.entrySet()) {
            String sqlType = entry.getKey();
            Pattern p = Pattern.compile(
                    "CREATE TYPE " + sqlType + " AS ENUM\\s*\\((.*?)\\);",
                    Pattern.DOTALL
            );
            Matcher m = p.matcher(sql);
            assertThat(m.find()).as("SQL ENUM %s exists", sqlType).isTrue();
            List<String> sqlValues = Arrays.stream(m.group(1).split(","))
                    .map(s -> s.replace("'", "").trim())
                    .toList();
            List<String> javaValues = Arrays.stream(entry.getValue())
                    .map(Enum::name)
                    .toList();
            assertThat(javaValues).as("Values for %s", sqlType).containsExactlyElementsOf(sqlValues);
        }
    }
}
