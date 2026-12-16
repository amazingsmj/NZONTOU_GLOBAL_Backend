-- =============================================================================
-- NZOUNTOU GLOBAL — Microservice : media-service
-- Schéma isolé : media_db (2 tables, 4 ENUMs)
-- Responsabilité : Métadonnées médias (WebP, HLS, PDF, DOCX), buckets MinIO
--                  Zero-Trust (Quarantaine / Public / Coffre Privé),
--                  scan ClamAV et détection de doublons visuels (pHash).
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE SCHEMA IF NOT EXISTS media_db;

-- -----------------------------------------------------------------------------
-- 1. Types ENUM (media_db)
-- -----------------------------------------------------------------------------
DO $$ BEGIN
    CREATE TYPE media_db.service_domain AS ENUM ('IMMO', 'AUTO', 'EVENTS', 'TRAVEL', 'PS');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE media_db.asset_kind AS ENUM ('IMAGE', 'VIDEO', 'PDF', 'DOCX');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE media_db.scan_status AS ENUM ('PENDING', 'CLEAN', 'INFECTED');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE media_db.visibility_level AS ENUM ('PUBLIC', 'PRIVATE_VAULT');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- -----------------------------------------------------------------------------
-- 2. Table : media_db.media_assets (13 colonnes essentielles)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS media_db.media_assets (
    id              UUID                      PRIMARY KEY DEFAULT gen_random_uuid(),
    domain          media_db.service_domain   NOT NULL,
    entity_id       UUID                      NOT NULL, -- ID logique de l'offre dans le pôle cible (0 FK inter-schémas)
    uploaded_by     UUID                      NOT NULL, -- ID logique utilisateur dans iam_db.users
    kind            media_db.asset_kind       NOT NULL,
    visibility      media_db.visibility_level NOT NULL DEFAULT 'PUBLIC',
    storage_key     TEXT                      NOT NULL,
    thumb_key       TEXT                      NULL,
    is_cover        BOOLEAN                   NOT NULL DEFAULT FALSE,
    sort_order      SMALLINT                  NOT NULL DEFAULT 0,
    perceptual_hash CHAR(64)                  NULL,
    scan_status     media_db.scan_status      NOT NULL DEFAULT 'PENDING',
    created_at      TIMESTAMPTZ               NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_media_single_cover
    ON media_db.media_assets (domain, entity_id) WHERE is_cover = TRUE;

CREATE INDEX IF NOT EXISTS idx_media_domain_entity
    ON media_db.media_assets (domain, entity_id, sort_order);

CREATE INDEX IF NOT EXISTS idx_media_perceptual_hash
    ON media_db.media_assets (perceptual_hash) WHERE perceptual_hash IS NOT NULL;

-- -----------------------------------------------------------------------------
-- 3. Table : media_db.duplicate_flags (6 colonnes — alertes anti-doublon)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS media_db.duplicate_flags (
    id                UUID                    PRIMARY KEY DEFAULT gen_random_uuid(),
    domain            media_db.service_domain NOT NULL,
    source_entity_id  UUID                    NOT NULL, -- ID logique offre existante
    suspect_entity_id UUID                    NOT NULL, -- ID logique offre soumise suspecte
    similarity_score  SMALLINT                NOT NULL CHECK (similarity_score BETWEEN 0 AND 100),
    resolved_at       TIMESTAMPTZ             NULL
);

CREATE INDEX IF NOT EXISTS idx_media_dup_unresolved
    ON media_db.duplicate_flags (domain, resolved_at) WHERE resolved_at IS NULL;

