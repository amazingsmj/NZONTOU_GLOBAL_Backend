-- =============================================================================
-- NZOUNTOU GLOBAL — Schéma PostgreSQL 16 Production (v2.0 • 10 Tables • 16 ENUMs)
-- Migration Flyway : V1__init_schema.sql
-- Socle : 6 tables cœur (5 pôles) + documents privés (.pdf/.docx) + vidéos HLS
--         + outbox_events (Outbox Pattern) + audit_logs + user_sessions.
-- =============================================================================

-- Extensions requises : UUID (pgcrypto), recherche floue (pg_trgm) & accents (unaccent)
BEGIN;

CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE EXTENSION IF NOT EXISTS unaccent;

-- -----------------------------------------------------------------------------
-- 1. Types ENUM métier & infrastructure (16 ENUMs)
-- -----------------------------------------------------------------------------
DO $$ BEGIN
    CREATE TYPE user_role AS ENUM ('BUYER', 'PARTNER', 'ADMIN', 'SUPER_ADMIN');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE pillar_code AS ENUM ('IMMO', 'AUTO', 'EVENTS', 'TRAVEL', 'PS');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE listing_status AS ENUM ('PENDING', 'ACTIVE', 'RESERVED', 'SOLD', 'REJECTED');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE alert_channel AS ENUM ('PUSH', 'WHATSAPP', 'BOTH');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE transaction_kind AS ENUM ('BOOKING', 'DEAL');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE transaction_stage AS ENUM (
        'PROSPECT', 'VISIT', 'NOTARY', 'DOCS_COLLECTED', 'DEPOSIT_PAID', 'PAID', 'CLOSED', 'CANCELLED'
    );
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE payment_method AS ENUM ('OM', 'MOMO', 'WA');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE media_kind AS ENUM ('IMAGE', 'VIDEO');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE processing_status AS ENUM ('UPLOADING', 'PROCESSING', 'READY', 'FAILED');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE document_type AS ENUM (
        'LAND_TITLE', 'SITE_PLAN', 'PASSPORT', 'VISA_FILE', 'CONTRACT_DOCX', 'INVOICE_PDF', 'KYC_REG', 'OTHER'
    );
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE document_visibility AS ENUM ('ADMIN_ONLY', 'PARTICIPANTS', 'BUYER_WATERMARKED');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE av_scan_status AS ENUM ('PENDING', 'CLEAN', 'INFECTED');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE ocr_status AS ENUM ('PENDING', 'DONE', 'FAILED', 'SKIPPED');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE queue_priority AS ENUM ('P0', 'P1', 'P2');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE outbox_status AS ENUM ('PENDING', 'PUBLISHED', 'FAILED');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE auth_surface AS ENUM ('MOBILE', 'WEB_PUBLIC', 'BACKOFFICE');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- -----------------------------------------------------------------------------
-- 2. Table : users (Acteurs, Partenaires certifiés, 2FA & RBAC)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id                   UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    phone_e164           VARCHAR(20)  NOT NULL UNIQUE CHECK (phone_e164 ~ '^\+[1-9][0-9]{6,14}$'),
    email                VARCHAR(180) NULL,
    full_name            VARCHAR(120) NOT NULL,
    org_name             VARCHAR(120) NULL,
    role                 user_role    NOT NULL DEFAULT 'BUYER',
    city                 VARCHAR(60)  NOT NULL DEFAULT 'Yaoundé',
    password_hash        VARCHAR(255) NULL,
    totp_secret_enc      TEXT         NULL,
    totp_enabled         BOOLEAN      NOT NULL DEFAULT FALSE,
    is_verified          BOOLEAN      NOT NULL DEFAULT FALSE,
    is_partner_certified BOOLEAN      NOT NULL DEFAULT FALSE,
    is_active            BOOLEAN      NOT NULL DEFAULT TRUE,
    wa_opt_in            BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_users_totp_secret CHECK (NOT totp_enabled OR totp_secret_enc IS NOT NULL)
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_users_email_lower
    ON users (LOWER(email)) WHERE email IS NOT NULL;

-- -----------------------------------------------------------------------------
-- 3. Table : listings (Cœur Catalogue Unifié 5 Pôles, SEO Slug & Jauge Stock)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS listings (
    id                UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    ref_code          VARCHAR(24)    NOT NULL UNIQUE,
    slug              VARCHAR(220)   NOT NULL UNIQUE,
    owner_id          UUID           NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    pillar            pillar_code    NOT NULL,
    subtype           VARCHAR(40)    NOT NULL,
    title             VARCHAR(180)   NOT NULL,
    description       TEXT           NOT NULL DEFAULT '',
    price_fcfa        BIGINT         NULL CHECK (price_fcfa IS NULL OR price_fcfa >= 0),
    commission_fcfa   BIGINT         NOT NULL DEFAULT 0 CHECK (commission_fcfa >= 0),
    city              VARCHAR(60)    NOT NULL DEFAULT 'Yaoundé',
    neighborhood      VARCHAR(80)    NOT NULL DEFAULT '',
    status            listing_status NOT NULL DEFAULT 'PENDING',
    stock_total       INTEGER        NULL CHECK (stock_total IS NULL OR stock_total >= 0),
    stock_remaining   INTEGER        NULL CHECK (stock_remaining IS NULL OR stock_remaining >= 0),
    attributes_json   JSONB          NOT NULL DEFAULT '{}'::jsonb,
    wa_clicks         INTEGER        NOT NULL DEFAULT 0 CHECK (wa_clicks >= 0),
    last_confirmed_at TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    created_at        TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_listings_stock_bounds CHECK (stock_remaining IS NULL OR stock_total IS NULL OR stock_remaining <= stock_total)
);

CREATE INDEX IF NOT EXISTS idx_listings_pillar_status_city
    ON listings (pillar, status, city, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_listings_neighborhood
    ON listings (neighborhood);

CREATE INDEX IF NOT EXISTS idx_listings_title_trgm
    ON listings USING GIN (title gin_trgm_ops);

CREATE INDEX IF NOT EXISTS idx_listings_attributes_gin
    ON listings USING GIN (attributes_json);

CREATE INDEX IF NOT EXISTS idx_listings_freshness
    ON listings (last_confirmed_at) WHERE status = 'ACTIVE';

-- -----------------------------------------------------------------------------
-- 4. Table : media (Vitrine Publique Uniquement : Photos WebP & Vidéos HLS)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS media (
    id                UUID              PRIMARY KEY DEFAULT gen_random_uuid(),
    listing_id        UUID              NOT NULL REFERENCES listings(id) ON DELETE CASCADE,
    media_kind        media_kind        NOT NULL DEFAULT 'IMAGE',
    storage_key       TEXT              NOT NULL UNIQUE,
    url_webp          TEXT              NULL,
    url_thumb         TEXT              NULL,
    hls_manifest_key  TEXT              NULL,
    mime_type         VARCHAR(100)      NOT NULL DEFAULT 'image/webp',
    size_bytes        BIGINT            NOT NULL DEFAULT 0 CHECK (size_bytes >= 0),
    duration_sec      INTEGER           NULL CHECK (duration_sec IS NULL OR duration_sec >= 0),
    processing_status processing_status NOT NULL DEFAULT 'UPLOADING',
    is_cover          BOOLEAN           NOT NULL DEFAULT FALSE,
    sort_order        SMALLINT          NOT NULL DEFAULT 0 CHECK (sort_order >= 0),
    perceptual_hash   CHAR(64)          NULL,
    deleted_at        TIMESTAMPTZ       NULL,
    created_at        TIMESTAMPTZ       NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_media_listing_order
    ON media (listing_id, sort_order) WHERE deleted_at IS NULL;

CREATE UNIQUE INDEX IF NOT EXISTS uq_media_single_cover
    ON media (listing_id) WHERE is_cover = TRUE AND deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_media_phash
    ON media (perceptual_hash) WHERE perceptual_hash IS NOT NULL AND deleted_at IS NULL;

-- -----------------------------------------------------------------------------
-- 5. Table : documents (Coffre-Fort Privé Zero-Trust : PDF natifs/scannés & DOCX)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS documents (
    id                  UUID                PRIMARY KEY DEFAULT gen_random_uuid(),
    listing_id          UUID                NULL REFERENCES listings(id) ON DELETE SET NULL,
    transaction_id      UUID                NULL,
    owner_user_id       UUID                NULL REFERENCES users(id) ON DELETE SET NULL,
    uploaded_by         UUID                NOT NULL REFERENCES users(id) ON DELETE RESTRICT,
    doc_type            document_type       NOT NULL,
    visibility          document_visibility NOT NULL DEFAULT 'ADMIN_ONLY',
    original_filename   VARCHAR(255)        NOT NULL,
    mime_type           VARCHAR(120)        NOT NULL,
    size_bytes          BIGINT              NOT NULL CHECK (size_bytes > 0),
    sha256_hash         CHAR(64)            NOT NULL,
    bucket_key          TEXT                NOT NULL UNIQUE,
    preview_pdf_key     TEXT                NULL,
    av_scan_status      av_scan_status      NOT NULL DEFAULT 'PENDING',
    ocr_status          ocr_status          NOT NULL DEFAULT 'PENDING',
    ocr_text_encrypted  TEXT                NULL,
    retention_until     TIMESTAMPTZ         NULL,
    deleted_at          TIMESTAMPTZ         NULL,
    created_at          TIMESTAMPTZ         NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_documents_listing
    ON documents (listing_id) WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_documents_transaction
    ON documents (transaction_id) WHERE deleted_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_documents_sha256
    ON documents (sha256_hash);

-- -----------------------------------------------------------------------------
-- 6. Table : favorites (Favoris Synchronisés & Alerte Baisse de Prix)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS favorites (
    user_id          UUID   NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    listing_id       UUID   NOT NULL REFERENCES listings(id) ON DELETE CASCADE,
    saved_price_fcfa BIGINT NULL CHECK (saved_price_fcfa IS NULL OR saved_price_fcfa >= 0),
    PRIMARY KEY (user_id, listing_id)
);

-- -----------------------------------------------------------------------------
-- 7. Table : alerts (Alertes Critères Push & WhatsApp)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS alerts (
    id            UUID          PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id       UUID          NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    pillar        pillar_code   NOT NULL,
    criteria_json JSONB         NOT NULL DEFAULT '{}'::jsonb,
    channel       alert_channel NOT NULL DEFAULT 'BOTH',
    is_active     BOOLEAN       NOT NULL DEFAULT TRUE
);

CREATE INDEX IF NOT EXISTS idx_alerts_active_pillar
    ON alerts (pillar) WHERE is_active = TRUE;

-- -----------------------------------------------------------------------------
-- 8. Table : transactions (Billetterie Idempotente OM/MoMo, Devis B2B & CRM)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS transactions (
    id              UUID              PRIMARY KEY DEFAULT gen_random_uuid(),
    listing_id      UUID              NOT NULL REFERENCES listings(id) ON DELETE RESTRICT,
    buyer_id        UUID              NULL REFERENCES users(id) ON DELETE SET NULL,
    broker_id       UUID              NULL REFERENCES users(id) ON DELETE SET NULL,
    kind            transaction_kind  NOT NULL,
    customer_phone  VARCHAR(20)       NOT NULL,
    stage_status    transaction_stage NOT NULL DEFAULT 'PROSPECT',
    amount_fcfa     BIGINT            NOT NULL DEFAULT 0 CHECK (amount_fcfa >= 0),
    commission_fcfa BIGINT            NOT NULL DEFAULT 0 CHECK (commission_fcfa >= 0),
    payment_method  payment_method    NOT NULL DEFAULT 'WA',
    idempotency_key VARCHAR(80)       NULL UNIQUE,
    provider_tx_id  VARCHAR(120)      NULL UNIQUE,
    qr_token_hash   CHAR(64)          NULL UNIQUE,
    checked_in_at   TIMESTAMPTZ       NULL,
    meta_json       JSONB             NOT NULL DEFAULT '{}'::jsonb,
    created_at      TIMESTAMPTZ       NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ       NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_tx_online_idempotency CHECK (payment_method NOT IN ('OM', 'MOMO') OR idempotency_key IS NOT NULL),
    CONSTRAINT chk_tx_checkin_paid CHECK (checked_in_at IS NULL OR stage_status IN ('PAID', 'CLOSED'))
);

ALTER TABLE documents
    ADD CONSTRAINT fk_documents_transaction
    FOREIGN KEY (transaction_id) REFERENCES transactions(id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_transactions_listing
    ON transactions (listing_id);

CREATE INDEX IF NOT EXISTS idx_transactions_buyer
    ON transactions (buyer_id) WHERE buyer_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_transactions_broker
    ON transactions (broker_id) WHERE broker_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_transactions_kind_stage
    ON transactions (kind, stage_status, updated_at DESC);

-- -----------------------------------------------------------------------------
-- 9. Table : outbox_events (Transactional Outbox -> Queues Redis P0/P1/P2)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS outbox_events (
    id             UUID           PRIMARY KEY DEFAULT gen_random_uuid(),
    aggregate_type VARCHAR(60)    NOT NULL,
    aggregate_id   UUID           NOT NULL,
    event_type     VARCHAR(80)    NOT NULL,
    queue_priority queue_priority NOT NULL DEFAULT 'P1',
    payload_json   JSONB          NOT NULL,
    status         outbox_status  NOT NULL DEFAULT 'PENDING',
    retry_count    SMALLINT       NOT NULL DEFAULT 0 CHECK (retry_count >= 0),
    next_retry_at  TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    last_error     TEXT           NULL,
    created_at     TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    published_at   TIMESTAMPTZ    NULL
);

CREATE INDEX IF NOT EXISTS idx_outbox_pending_poll
    ON outbox_events (queue_priority, next_retry_at)
    WHERE status = 'PENDING';

-- -----------------------------------------------------------------------------
-- 10. Table : audit_logs (Traçabilité Immuable : Modération, Paiements, Docs TF)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS audit_logs (
    id            UUID        PRIMARY KEY DEFAULT gen_random_uuid(),
    actor_user_id UUID        NULL REFERENCES users(id) ON DELETE SET NULL,
    action        VARCHAR(80) NOT NULL,
    resource_type VARCHAR(60) NOT NULL,
    resource_id   UUID        NULL,
    ip_address    VARCHAR(45) NULL,
    user_agent    VARCHAR(255) NULL,
    details_json  JSONB       NOT NULL DEFAULT '{}'::jsonb,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_audit_resource
    ON audit_logs (resource_type, resource_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_audit_actor
    ON audit_logs (actor_user_id, created_at DESC) WHERE actor_user_id IS NOT NULL;

-- -----------------------------------------------------------------------------
-- 11. Table : user_sessions (Refresh Tokens Hashés & Révocation Multi-Surfaces)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS user_sessions (
    id                     UUID         PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id                UUID         NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_family_id        UUID         NOT NULL DEFAULT gen_random_uuid(),
    replaced_by_session_id UUID         NULL REFERENCES user_sessions(id) ON DELETE SET NULL,
    surface                auth_surface NOT NULL,
    refresh_token_hash     CHAR(64)     NOT NULL UNIQUE,
    device_label           VARCHAR(120) NULL,
    ip_address             VARCHAR(45)  NULL,
    expires_at             TIMESTAMPTZ  NOT NULL,
    revoked_at             TIMESTAMPTZ  NULL,
    created_at             TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    CONSTRAINT chk_sessions_expiry CHECK (expires_at > created_at)
);

CREATE INDEX IF NOT EXISTS idx_sessions_user_active
    ON user_sessions (user_id) WHERE revoked_at IS NULL;

-- -----------------------------------------------------------------------------
-- 12. Triggers automatiques (updated_at & immuabilité audit_logs)
-- -----------------------------------------------------------------------------
CREATE OR REPLACE FUNCTION set_updated_at()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = NOW();
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_users_updated_at ON users;
CREATE TRIGGER trg_users_updated_at
    BEFORE UPDATE ON users
    FOR EACH ROW
    EXECUTE FUNCTION set_updated_at();

DROP TRIGGER IF EXISTS trg_listings_updated_at ON listings;
CREATE TRIGGER trg_listings_updated_at
    BEFORE UPDATE ON listings
    FOR EACH ROW
    EXECUTE FUNCTION set_updated_at();

DROP TRIGGER IF EXISTS trg_transactions_updated_at ON transactions;
CREATE TRIGGER trg_transactions_updated_at
    BEFORE UPDATE ON transactions
    FOR EACH ROW
    EXECUTE FUNCTION set_updated_at();

CREATE OR REPLACE FUNCTION prevent_audit_log_mutation()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'audit_logs est strictement append-only (UPDATE/DELETE interdit)';
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_audit_logs_immutable ON audit_logs;
CREATE TRIGGER trg_audit_logs_immutable
    BEFORE UPDATE OR DELETE ON audit_logs
    FOR EACH ROW
    EXECUTE FUNCTION prevent_audit_log_mutation();

COMMIT;
