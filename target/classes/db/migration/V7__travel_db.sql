-- =============================================================================
-- NZOUNTOU GLOBAL — Microservice : travel-service
-- Schéma isolé : travel_db (2 tables, 3 ENUMs)
-- Responsabilité : Programmes TRAVEL AGENCY (Études, Travail, Formations,
--                  Billets d'avion, Visas, Séjours, Navettes) et suivi
--                  de dossiers candidats / voyageurs.
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE SCHEMA IF NOT EXISTS travel_db;

-- -----------------------------------------------------------------------------
-- 1. Types ENUM (travel_db)
-- -----------------------------------------------------------------------------
DO $$ BEGIN
    CREATE TYPE travel_db.program_type AS ENUM (
        'STUDY', 'WORK', 'TRAINING', 'FLIGHT', 'VISA', 'STAY', 'SHUTTLE'
    );
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE travel_db.offer_status AS ENUM (
        'PENDING', 'ACTIVE', 'CLOSED', 'EXPIRED', 'REJECTED'
    );
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE travel_db.file_stage AS ENUM (
        'INQUIRY', 'DOCS_PENDING', 'SUBMITTED', 'APPROVED', 'CLOSED'
    );
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- -----------------------------------------------------------------------------
-- 2. Table : travel_db.travel_offers (14 colonnes essentielles)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS travel_db.travel_offers (
    id                  UUID                   PRIMARY KEY DEFAULT gen_random_uuid(),
    ref_code            VARCHAR(24)            NOT NULL UNIQUE,
    owner_user_id       UUID                   NOT NULL, -- ID logique iam_db.users
    program_type        travel_db.program_type NOT NULL,
    title               VARCHAR(180)           NOT NULL,
    description         TEXT                   NOT NULL,
    destination_country VARCHAR(80)            NOT NULL,
    departure_city      VARCHAR(60)            NOT NULL DEFAULT 'Yaoundé',
    eligibility_level   VARCHAR(120)           NULL,
    required_docs       TEXT                   NULL,
    price_fcfa          BIGINT                 NULL,
    installment_allowed BOOLEAN                NOT NULL DEFAULT FALSE,
    status              travel_db.offer_status NOT NULL DEFAULT 'PENDING',
    updated_at          TIMESTAMPTZ            NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_travel_status_program_dest
    ON travel_db.travel_offers (status, program_type, destination_country);

-- -----------------------------------------------------------------------------
-- 3. Table : travel_db.travel_files (7 colonnes — dossiers candidats/clients)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS travel_db.travel_files (
    id                UUID                 PRIMARY KEY DEFAULT gen_random_uuid(),
    travel_offer_id   UUID                 NOT NULL REFERENCES travel_db.travel_offers(id) ON DELETE RESTRICT,
    applicant_user_id UUID                 NULL, -- ID logique iam_db.users (si inscrit)
    applicant_name    VARCHAR(120)         NOT NULL,
    applicant_phone   VARCHAR(20)          NOT NULL,
    stage             travel_db.file_stage NOT NULL DEFAULT 'INQUIRY',
    updated_at        TIMESTAMPTZ          NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_travel_files_offer_stage
    ON travel_db.travel_files (travel_offer_id, stage);

