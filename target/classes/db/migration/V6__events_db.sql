-- =============================================================================
-- NZOUNTOU GLOBAL — Microservice : events-service
-- Schéma isolé : events_db (2 tables, 3 ENUMs)
-- Responsabilité : Prestations événementielles (Photo, Vidéo 4K, Drone,
--                  Wedding Planner) et Sorties / Billetterie (places,
--                  inscriptions & QR code d'accès).
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE SCHEMA IF NOT EXISTS events_db;

-- -----------------------------------------------------------------------------
-- 1. Types ENUM (events_db)
-- -----------------------------------------------------------------------------
DO $$ BEGIN
    CREATE TYPE events_db.event_category AS ENUM (
        'PHOTO', 'VIDEO_4K', 'DRONE', 'WEDDING_PLANNER', 'OUTING_TICKET'
    );
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE events_db.offer_status AS ENUM (
        'PENDING', 'ACTIVE', 'FULL', 'CLOSED', 'REJECTED'
    );
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE events_db.registration_status AS ENUM (
        'REQUESTED', 'CONFIRMED', 'CHECKED_IN', 'CANCELLED'
    );
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- -----------------------------------------------------------------------------
-- 2. Table : events_db.event_offers (14 colonnes essentielles)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS events_db.event_offers (
    id              UUID                     PRIMARY KEY DEFAULT gen_random_uuid(),
    ref_code        VARCHAR(24)              NOT NULL UNIQUE,
    owner_user_id   UUID                     NOT NULL, -- ID logique iam_db.users
    category        events_db.event_category NOT NULL,
    title           VARCHAR(180)             NOT NULL,
    description     TEXT                     NOT NULL,
    city            VARCHAR(60)              NOT NULL DEFAULT 'Yaoundé',
    venue           VARCHAR(140)             NULL,
    event_date      TIMESTAMPTZ              NULL,
    price_fcfa      BIGINT                   NULL,
    capacity        INT                      NULL,
    seats_remaining INT                      NULL,
    status          events_db.offer_status   NOT NULL DEFAULT 'PENDING',
    updated_at      TIMESTAMPTZ              NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_events_status_date
    ON events_db.event_offers (status, event_date);

-- -----------------------------------------------------------------------------
-- 3. Table : events_db.event_registrations (8 colonnes — demandes & QR pass)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS events_db.event_registrations (
    id               UUID                          PRIMARY KEY DEFAULT gen_random_uuid(),
    event_offer_id   UUID                          NOT NULL REFERENCES events_db.event_offers(id) ON DELETE RESTRICT,
    attendee_user_id UUID                          NULL, -- ID logique iam_db.users (si inscrit)
    attendee_name    VARCHAR(120)                  NOT NULL,
    attendee_phone   VARCHAR(20)                   NOT NULL,
    seats_count      SMALLINT                      NOT NULL DEFAULT 1,
    qr_code_token    VARCHAR(128)                  NULL UNIQUE,
    status           events_db.registration_status NOT NULL DEFAULT 'REQUESTED'
);

CREATE INDEX IF NOT EXISTS idx_events_reg_offer_status
    ON events_db.event_registrations (event_offer_id, status);

