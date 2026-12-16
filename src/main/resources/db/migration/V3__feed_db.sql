-- =============================================================================
-- NZOUNTOU GLOBAL — Microservice : feed-engagement-service
-- Schéma isolé : feed_db (4 tables, 4 ENUMs)
-- Responsabilité : Remplaçant du groupe WhatsApp NZOUNTOU GLOBAL :
--                  Fil d'opportunités unifié (Read-Model CQRS alimenté par
--                  Outbox -> Redis Streams), recherche floue, favoris,
--                  alertes WhatsApp/Push, suivi léger des mises en relation
--                  et signalement d'annonces déjà vendues / expirées.
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE EXTENSION IF NOT EXISTS unaccent;
CREATE SCHEMA IF NOT EXISTS feed_db;

-- -----------------------------------------------------------------------------
-- 1. Types ENUM (feed_db)
-- -----------------------------------------------------------------------------
DO $$ BEGIN
    CREATE TYPE feed_db.pillar_code AS ENUM ('IMMO', 'AUTO', 'EVENTS', 'TRAVEL', 'PS');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE feed_db.item_status AS ENUM ('ACTIVE', 'RESERVED', 'SOLD', 'EXPIRED');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE feed_db.alert_channel AS ENUM ('PUSH', 'WHATSAPP', 'BOTH');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE feed_db.contact_stage AS ENUM ('PROSPECT', 'VISIT', 'NEGOTIATION', 'CLOSED', 'CANCELLED');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- -----------------------------------------------------------------------------
-- 2. Table : feed_db.feed_items (15 cols — Read-Model CQRS du fil unifié)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS feed_db.feed_items (
    id            UUID                PRIMARY KEY, -- Même UUID que l'offre source (IMMO/AUTO/EVENTS/TRAVEL/PS)
    pillar        feed_db.pillar_code NOT NULL,
    ref_code      VARCHAR(24)         NOT NULL UNIQUE,
    slug          VARCHAR(200)        NOT NULL UNIQUE,
    owner_user_id UUID                NOT NULL, -- ID logique iam_db.users
    title         VARCHAR(180)        NOT NULL,
    summary       VARCHAR(280)        NOT NULL,
    price_fcfa    BIGINT              NULL,
    city          VARCHAR(60)         NOT NULL,
    neighborhood  VARCHAR(80)         NULL,
    cover_url     TEXT                NULL,
    status        feed_db.item_status NOT NULL DEFAULT 'ACTIVE',
    wa_clicks     INT                 NOT NULL DEFAULT 0,
    expires_at    TIMESTAMPTZ         NOT NULL,
    published_at  TIMESTAMPTZ         NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_feed_items_title_trgm
    ON feed_db.feed_items USING GIN (title gin_trgm_ops);

CREATE INDEX IF NOT EXISTS idx_feed_items_pillar_status_pub
    ON feed_db.feed_items (pillar, status, published_at DESC);

CREATE INDEX IF NOT EXISTS idx_feed_items_city_neighborhood
    ON feed_db.feed_items (city, neighborhood);

-- -----------------------------------------------------------------------------
-- 3. Table : feed_db.favorites (3 colonnes — favoris & baisse de prix)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS feed_db.favorites (
    user_id          UUID   NOT NULL, -- ID logique iam_db.users
    feed_item_id     UUID   NOT NULL REFERENCES feed_db.feed_items(id) ON DELETE CASCADE,
    saved_price_fcfa BIGINT NULL,
    PRIMARY KEY (user_id, feed_item_id)
);

-- -----------------------------------------------------------------------------
-- 4. Table : feed_db.alerts (8 colonnes — alertes ciblées WhatsApp / Push)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS feed_db.alerts (
    id             UUID                  PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id        UUID                  NOT NULL, -- ID logique iam_db.users
    pillar         feed_db.pillar_code   NULL,
    city           VARCHAR(60)           NULL,
    max_price_fcfa BIGINT                NULL,
    keyword        VARCHAR(100)          NULL,
    channel        feed_db.alert_channel NOT NULL DEFAULT 'WHATSAPP',
    is_active      BOOLEAN               NOT NULL DEFAULT TRUE
);

CREATE INDEX IF NOT EXISTS idx_feed_alerts_active
    ON feed_db.alerts (pillar, city) WHERE is_active = TRUE;

-- -----------------------------------------------------------------------------
-- 5. Table : feed_db.contact_leads (9 colonnes — mise en relation & fraîcheur)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS feed_db.contact_leads (
    id                   UUID                  PRIMARY KEY DEFAULT gen_random_uuid(),
    feed_item_id         UUID                  NOT NULL REFERENCES feed_db.feed_items(id) ON DELETE CASCADE,
    buyer_user_id        UUID                  NULL, -- ID logique iam_db.users (si connecté)
    partner_user_id      UUID                  NOT NULL, -- ID logique iam_db.users
    buyer_phone          VARCHAR(20)           NULL,
    stage                feed_db.contact_stage NOT NULL DEFAULT 'PROSPECT',
    reported_unavailable BOOLEAN               NOT NULL DEFAULT FALSE,
    notes                VARCHAR(280)          NULL,
    updated_at           TIMESTAMPTZ           NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_feed_leads_partner_stage
    ON feed_db.contact_leads (partner_user_id, stage, updated_at DESC);

