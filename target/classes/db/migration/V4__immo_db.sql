-- =============================================================================
-- NZOUNTOU GLOBAL — Microservice : immo-service
-- Schéma isolé : immo_db (1 table, 3 ENUMs)
-- Responsabilité : Offres immobilières & foncières (Immeubles de rapport,
--                  Villas, Terrains titrés, Locations, Immatriculation,
--                  Lotissement) + contrôle fraîcheur J+15.
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE SCHEMA IF NOT EXISTS immo_db;

-- -----------------------------------------------------------------------------
-- 1. Types ENUM (immo_db)
-- -----------------------------------------------------------------------------
DO $$ BEGIN
    CREATE TYPE immo_db.immo_category AS ENUM (
        'BUILDING', 'VILLA', 'LAND', 'RENTAL', 'TITLING', 'SUBDIVISION'
    );
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE immo_db.land_title_status AS ENUM (
        'TF_IN_HAND', 'MUTATION', 'TITLING_IN_PROGRESS', 'SUBDIVISION_APPROVED', 'CUSTOMARY'
    );
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE immo_db.offer_status AS ENUM (
        'PENDING', 'ACTIVE', 'RESERVED', 'SOLD', 'EXPIRED', 'REJECTED'
    );
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- -----------------------------------------------------------------------------
-- 2. Table : immo_db.properties (19 colonnes essentielles)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS immo_db.properties (
    id                 UUID                      PRIMARY KEY DEFAULT gen_random_uuid(),
    ref_code           VARCHAR(24)               NOT NULL UNIQUE,
    owner_user_id      UUID                      NOT NULL, -- ID logique iam_db.users
    category           immo_db.immo_category     NOT NULL,
    title              VARCHAR(180)              NOT NULL,
    description        TEXT                      NOT NULL,
    city               VARCHAR(60)               NOT NULL DEFAULT 'Yaoundé',
    neighborhood       VARCHAR(80)               NOT NULL,
    price_fcfa         BIGINT                    NULL,
    price_per_sqm_fcfa INT                       NULL,
    commission_fcfa    BIGINT                    NOT NULL DEFAULT 0,
    area_sqm           NUMERIC(12,2)             NULL,
    is_subdividable    BOOLEAN                   NOT NULL DEFAULT FALSE,
    monthly_rent_fcfa  BIGINT                    NULL,
    title_status       immo_db.land_title_status NOT NULL,
    single_signatory   BOOLEAN                   NOT NULL DEFAULT FALSE,
    status             immo_db.offer_status      NOT NULL DEFAULT 'PENDING',
    expires_at         TIMESTAMPTZ               NOT NULL,
    updated_at         TIMESTAMPTZ               NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_immo_status_city_neighborhood
    ON immo_db.properties (status, city, neighborhood);

CREATE INDEX IF NOT EXISTS idx_immo_owner
    ON immo_db.properties (owner_user_id, status);

