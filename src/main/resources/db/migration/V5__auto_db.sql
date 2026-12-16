-- =============================================================================
-- NZOUNTOU GLOBAL — Microservice : auto-service
-- Schéma isolé : auto_db (1 table, 4 ENUMs)
-- Responsabilité : Offres automobiles (Vente, Location avec/sans chauffeur,
--                  Spécial VTC/Yango, 4x4/SUV, Pièces détachées) avec
--                  spécificités mécaniques & transparence commission.
-- =============================================================================

CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE SCHEMA IF NOT EXISTS auto_db;

-- -----------------------------------------------------------------------------
-- 1. Types ENUM (auto_db)
-- -----------------------------------------------------------------------------
DO $$ BEGIN
    CREATE TYPE auto_db.auto_category AS ENUM (
        'SALE', 'RENTAL', 'RENTAL_WITH_DRIVER', 'VTC_YANGO', 'SUV_4X4', 'SPARE_PART'
    );
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE auto_db.transmission_type AS ENUM ('MANUAL', 'AUTOMATIC');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE auto_db.steering_side AS ENUM ('LHD_DIRECT', 'CONVERTED');
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

DO $$ BEGIN
    CREATE TYPE auto_db.offer_status AS ENUM (
        'PENDING', 'ACTIVE', 'RESERVED', 'SOLD', 'EXPIRED', 'REJECTED'
    );
EXCEPTION WHEN duplicate_object THEN NULL; END $$;

-- -----------------------------------------------------------------------------
-- 2. Table : auto_db.vehicles (20 colonnes essentielles)
-- -----------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS auto_db.vehicles (
    id                  UUID                      PRIMARY KEY DEFAULT gen_random_uuid(),
    ref_code            VARCHAR(24)               NOT NULL UNIQUE,
    owner_user_id       UUID                      NOT NULL, -- ID logique iam_db.users
    category            auto_db.auto_category     NOT NULL,
    title               VARCHAR(180)              NOT NULL,
    description         TEXT                      NOT NULL,
    brand               VARCHAR(60)               NOT NULL,
    model               VARCHAR(60)               NOT NULL,
    model_year          SMALLINT                  NULL,
    horsepower_cv       SMALLINT                  NULL,
    transmission        auto_db.transmission_type NULL,
    steering            auto_db.steering_side     NULL,
    engine_unopened     BOOLEAN                   NOT NULL DEFAULT FALSE,
    never_used_as_taxi  BOOLEAN                   NOT NULL DEFAULT FALSE,
    city                VARCHAR(60)               NOT NULL DEFAULT 'Yaoundé',
    price_fcfa          BIGINT                    NULL,
    commission_fcfa     BIGINT                    NOT NULL DEFAULT 0,
    status              auto_db.offer_status      NOT NULL DEFAULT 'PENDING',
    expires_at          TIMESTAMPTZ               NOT NULL,
    updated_at          TIMESTAMPTZ               NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_auto_status_category_brand
    ON auto_db.vehicles (status, category, brand, model);

CREATE INDEX IF NOT EXISTS idx_auto_owner
    ON auto_db.vehicles (owner_user_id, status);

